import Darwin
import Foundation
import os

public enum AdbDeveloperError: Error, Sendable, Equatable, LocalizedError {
    case adbNotFound
    case emptySerial
    case emptyCommand
    case invalidPackageName(String)
    case invalidDeepLinkUri
    case invalidDisplayOverride
    case commandFailed(command: String, exitCode: Int32, detail: String)

    public var errorDescription: String? {
        switch self {
        case .adbNotFound:
            return OpalL10n.text("adb.err.not_found")
        case .emptySerial:
            return OpalL10n.text("dev.err.no_device")
        case .emptyCommand:
            return OpalL10n.text("dev.err.empty_command")
        case .invalidPackageName(let pkg):
            return OpalL10n.format("dev.err.invalid_package_fmt", pkg)
        case .invalidDeepLinkUri:
            return OpalL10n.text("dev.err.invalid_uri")
        case .invalidDisplayOverride:
            return OpalL10n.text("dev.err.invalid_override")
        case let .commandFailed(command, code, detail):
            let clean = detail.trimmingCharacters(in: .whitespacesAndNewlines)
            return OpalL10n.format("adb.err.cmd_failed_fmt", code, clean.isEmpty ? command : clean)
        }
    }
}

/// Actor-isolated Android Developer Mode service backed by `AdbManager.locateAdb()` and `ProcessRunner`.
/// Manages live `adb logcat` streaming with guaranteed subprocess teardown, ADB shell & quick actions,
/// port reverse/forward rules, deep links, package controls, and Android UI QA debug toggles.
public actor AdbDeveloperService {
    private static let quickTimeoutSeconds: Double = 10.0
    public static let shellTimeoutSeconds: Double = 18.0
    private static let screenshotTimeoutSeconds: Double = 15.0
    private static let initialLogcatTailLines: Int = 200
    private static let sigkillGraceNs: UInt64 = 200_000_000

    private final class LogcatProcessBox: Sendable {
        struct State {
            var token: UUID?
            var process: Process?
            var stdoutRead: FileHandle?
            var stderrRead: FileHandle?
        }

        let state = OSAllocatedUnfairLock(initialState: State())

        func install(token: UUID, process: Process, stdoutRead: FileHandle, stderrRead: FileHandle) {
            let previous = state.withLock { s -> (Process?, FileHandle?, FileHandle?) in
                let prev = (s.process, s.stdoutRead, s.stderrRead)
                s.token = token
                s.process = process
                s.stdoutRead = stdoutRead
                s.stderrRead = stderrRead
                return prev
            }
            Self.terminateHandles(process: previous.0, stdout: previous.1, stderr: previous.2)
        }

        func terminate(ifMatching token: UUID? = nil) {
            let target = state.withLock { s -> (Process?, FileHandle?, FileHandle?) in
                if let token, s.token != token {
                    return (nil, nil, nil)
                }
                let prev = (s.process, s.stdoutRead, s.stderrRead)
                s.token = nil
                s.process = nil
                s.stdoutRead = nil
                s.stderrRead = nil
                return prev
            }
            Self.terminateHandles(process: target.0, stdout: target.1, stderr: target.2)
        }

        private static func terminateHandles(process: Process?, stdout: FileHandle?, stderr: FileHandle?) {
            stdout?.readabilityHandler = nil
            stderr?.readabilityHandler = nil
            try? stdout?.close()
            try? stderr?.close()
            guard let process, process.isRunning else { return }
            let pid = process.processIdentifier
            process.terminate()
            if pid > 0 {
                Task.detached(priority: .utility) {
                    try? await Task.sleep(nanoseconds: AdbDeveloperService.sigkillGraceNs)
                    if process.isRunning {
                        _ = Darwin.kill(pid, SIGKILL)
                    }
                }
            }
        }
    }

    private final class LogcatLineDecoder: Sendable {
        struct BufferState {
            var pending = Data()
            var nextId: UInt64 = 1
            var lastLevel: LogcatLevel = .info
            var lastTag: String = ""
            var lastPid: Int = 0
            var lastTid: Int = 0
            var lastTimestamp: String = ""
        }

        private let state = OSAllocatedUnfairLock(initialState: BufferState())

        func push(_ chunk: Data) -> [LogcatEntry] {
            state.withLock { s in
                s.pending.append(chunk)
                var entries: [LogcatEntry] = []
                while let newlineIndex = s.pending.firstIndex(of: 0x0A) {
                    let lineData = s.pending[s.pending.startIndex..<newlineIndex]
                    s.pending.removeSubrange(s.pending.startIndex...newlineIndex)
                    var line = String(decoding: lineData, as: UTF8.self)
                    if line.hasSuffix("\r") {
                        line.removeLast()
                    }
                    guard !line.isEmpty, !line.hasPrefix("--------- ") else { continue }
                    let entryId = s.nextId
                    s.nextId &+= 1
                    if let parsed = LogcatEntry.parseThreadtime(line, id: entryId) {
                        s.lastLevel = parsed.level
                        s.lastTag = parsed.tag
                        s.lastPid = parsed.pid
                        s.lastTid = parsed.tid
                        s.lastTimestamp = parsed.timestamp
                        entries.append(parsed)
                    } else if !s.lastTag.isEmpty {
                        entries.append(LogcatEntry(
                            id: entryId,
                            timestamp: s.lastTimestamp,
                            pid: s.lastPid,
                            tid: s.lastTid,
                            level: s.lastLevel,
                            tag: s.lastTag,
                            message: line,
                            rawLine: line
                        ))
                    }
                }
                return entries
            }
        }
    }

    private let adbManager: AdbManager
    private let commandExecutor: AdbManager.AdbCommandExecutor
    private nonisolated let activeLogcat = LogcatProcessBox()

    public init(
        adbManager: AdbManager,
        commandExecutor: AdbManager.AdbCommandExecutor? = nil
    ) {
        self.adbManager = adbManager
        self.commandExecutor = commandExecutor ?? { executable, arguments, timeout in
            let res = try await ProcessRunner.run(executable: executable, arguments: arguments, timeout: timeout)
            return (res.exitCode, res.stdout, res.stderr)
        }
    }

    deinit {
        activeLogcat.terminate()
    }

    /// Synchronously terminates any running `adb logcat` subprocess (safe from `@MainActor` teardown & toggle-OFF).
    public nonisolated func terminateActiveLogcatImmediately() {
        activeLogcat.terminate()
    }

    public func stopActiveLogcat() {
        activeLogcat.terminate()
    }

    // MARK: - Live Logcat

    /// Streams `adb -s <serial> logcat -v threadtime` into an `AsyncStream<LogcatEntry>`.
    /// Cancelling the consumer or calling `stopActiveLogcat()` terminates the subprocess immediately.
    public func startLogcat(
        serial: String,
        minLevel: LogcatLevel = .verbose
    ) -> AsyncStream<LogcatEntry> {
        let cleanSerial = serial.trimmingCharacters(in: .whitespacesAndNewlines)
        activeLogcat.terminate()

        guard !cleanSerial.isEmpty, let adbPath = adbManager.locateAdb() else {
            return AsyncStream { $0.finish() }
        }

        let token = UUID()
        let box = activeLogcat
        let decoder = LogcatLineDecoder()

        return AsyncStream(bufferingPolicy: .bufferingNewest(512)) { continuation in
            let process = Process()
            process.executableURL = URL(fileURLWithPath: adbPath)
            process.arguments = [
                "-s", cleanSerial,
                "logcat",
                "-v", "threadtime",
                "-T", String(Self.initialLogcatTailLines),
                minLevel.adbPriorityFilter,
            ]
            var env = ProcessInfo.processInfo.environment
            if env["ADB_MDNS"] == nil { env["ADB_MDNS"] = "0" }
            if env["ADB_MDNS_OPENSCREEN"] == nil { env["ADB_MDNS_OPENSCREEN"] = "0" }
            if env["ADB_MDNS_AUTO_CONNECT"] == nil { env["ADB_MDNS_AUTO_CONNECT"] = "" }
            process.environment = env

            let stdoutPipe = Pipe()
            let stderrPipe = Pipe()
            process.standardOutput = stdoutPipe
            process.standardError = stderrPipe

            let stdoutRead = stdoutPipe.fileHandleForReading
            let stderrRead = stderrPipe.fileHandleForReading

            box.install(token: token, process: process, stdoutRead: stdoutRead, stderrRead: stderrRead)

            stdoutRead.readabilityHandler = { fh in
                let data = fh.availableData
                if data.isEmpty {
                    fh.readabilityHandler = nil
                    return
                }
                for entry in decoder.push(data) {
                    continuation.yield(entry)
                }
            }
            stderrRead.readabilityHandler = { fh in
                let data = fh.availableData
                if data.isEmpty {
                    fh.readabilityHandler = nil
                }
            }

            process.terminationHandler = { _ in
                box.terminate(ifMatching: token)
                continuation.finish()
            }

            continuation.onTermination = { _ in
                box.terminate(ifMatching: token)
            }

            do {
                try process.run()
            } catch {
                OpalDeskLog.adb.error("Failed to start adb logcat on \(cleanSerial, privacy: .public): \(error.localizedDescription, privacy: .public)")
                box.terminate(ifMatching: token)
                continuation.finish()
            }
        }
    }

    public func clearLogcat(serial: String) async throws {
        _ = try await executeAdb(serial: serial, arguments: ["logcat", "-c"], timeout: Self.quickTimeoutSeconds)
    }

    // MARK: - ADB Shell & Quick Commands

    public func runShell(
        serial: String,
        command: String,
        timeout: Double = AdbDeveloperService.shellTimeoutSeconds
    ) async throws -> DevCommandResult {
        let trimmed = command.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else {
            throw AdbDeveloperError.emptyCommand
        }
        return try await executeTimed(
            serial: serial,
            displayCommand: trimmed,
            arguments: ["shell", trimmed],
            timeout: timeout
        )
    }

    public func restartZDeskDaemon(serial: String) async throws -> DevCommandResult {
        let cleanSerial = try validatedSerial(serial)
        let adbPath = try locateAdbOrThrow()
        let startNs = DispatchTime.now().uptimeNanoseconds
        try await AdbDaemonBootstrapper.restartDaemon(adbPath: adbPath, serial: cleanSerial)
        let elapsedMs = Int((DispatchTime.now().uptimeNanoseconds &- startNs) / 1_000_000)
        return DevCommandResult(
            command: "restart ZDesk daemon",
            stdout: OpalL10n.text("dev.quick.daemon_restarted"),
            stderr: "",
            exitCode: 0,
            durationMs: elapsedMs
        )
    }

    public func enableWifiAdb(serial: String, port: UInt16 = 5555) async throws -> DevCommandResult {
        try await executeTimed(
            serial: serial,
            displayCommand: "adb tcpip \(port)",
            arguments: ["tcpip", String(port)],
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func fetchForegroundActivity(serial: String) async throws -> ForegroundActivityInfo? {
        let script = """
        dumpsys activity activities 2>/dev/null | grep -E 'topResumedActivity|mResumedActivity|ResumedActivity|mFocusedApp' | head -n 12
        dumpsys window displays 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' | head -n 6
        """
        let res = try await runShell(serial: serial, command: script, timeout: Self.quickTimeoutSeconds)
        return ForegroundActivityInfo.parseForegroundActivity(from: res.stdout)
    }

    public func captureScreenshotToDesktop(serial: String, deviceLabel: String = "") async throws -> URL {
        let cleanSerial = try validatedSerial(serial)
        let adbPath = try locateAdbOrThrow()
        let remotePath = "/data/local/tmp/zdesk_dev_shot_\(UUID().uuidString.prefix(8)).png"

        let desktopDir = FileManager.default.urls(for: .desktopDirectory, in: .userDomainMask).first
            ?? URL(fileURLWithPath: NSHomeDirectory()).appendingPathComponent("Desktop", isDirectory: true)
        let cleanLabel = deviceLabel
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "/", with: "-")
            .replacingOccurrences(of: ":", with: "-")
            .replacingOccurrences(of: " ", with: "_")
        let stamp = Self.timestampStamp()
        let fileName = cleanLabel.isEmpty
            ? "ZDesk-ADB-Screenshot-\(stamp).png"
            : "ZDesk-ADB-\(cleanLabel)-\(stamp).png"
        let localURL = desktopDir.appendingPathComponent(fileName)

        let cap = try await commandExecutor(
            adbPath,
            ["-s", cleanSerial, "shell", "screencap", "-p", remotePath],
            Self.screenshotTimeoutSeconds
        )
        guard cap.exitCode == 0 else {
            throw AdbDeveloperError.commandFailed(command: "screencap", exitCode: cap.exitCode, detail: cap.stderr)
        }
        defer {
            Task.detached(priority: .utility) { [commandExecutor] in
                _ = try? await commandExecutor(adbPath, ["-s", cleanSerial, "shell", "rm", "-f", remotePath], 5.0)
            }
        }

        let pull = try await commandExecutor(
            adbPath,
            ["-s", cleanSerial, "pull", remotePath, localURL.path],
            Self.screenshotTimeoutSeconds
        )
        guard pull.exitCode == 0 else {
            throw AdbDeveloperError.commandFailed(command: "adb pull", exitCode: pull.exitCode, detail: pull.stderr)
        }
        return localURL
    }

    public func reboot(serial: String, recovery: Bool = false) async throws -> DevCommandResult {
        let args = recovery ? ["reboot", "recovery"] : ["reboot"]
        return try await executeTimed(
            serial: serial,
            displayCommand: recovery ? "adb reboot recovery" : "adb reboot",
            arguments: args,
            timeout: Self.quickTimeoutSeconds
        )
    }

    // MARK: - Port Forward & Reverse Manager

    public func listReverse(serial: String) async throws -> [AdbPortRule] {
        let cleanSerial = try validatedSerial(serial)
        let res = try await executeAdb(serial: cleanSerial, arguments: ["reverse", "--list"], timeout: Self.quickTimeoutSeconds)
        return AdbPortRule.parsePortRules(res.stdout, direction: .reverse, defaultSerial: cleanSerial)
    }

    public func addReverse(serial: String, remotePort: UInt16, localPort: UInt16) async throws {
        _ = try await executeAdb(
            serial: serial,
            arguments: ["reverse", "tcp:\(remotePort)", "tcp:\(localPort)"],
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func removeReverse(serial: String, remoteSpec: String) async throws {
        _ = try await executeAdb(
            serial: serial,
            arguments: ["reverse", "--remove", remoteSpec],
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func listForward(serial: String) async throws -> [AdbPortRule] {
        let cleanSerial = try validatedSerial(serial)
        let res = try await executeAdb(serial: cleanSerial, arguments: ["forward", "--list"], timeout: Self.quickTimeoutSeconds)
        return AdbPortRule.parsePortRules(res.stdout, direction: .forward, defaultSerial: cleanSerial, filterSerial: cleanSerial)
    }

    public func addForward(serial: String, localPort: UInt16, remotePort: UInt16) async throws {
        _ = try await executeAdb(
            serial: serial,
            arguments: ["forward", "tcp:\(localPort)", "tcp:\(remotePort)"],
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func removeForward(serial: String, localSpec: String) async throws {
        _ = try await executeAdb(
            serial: serial,
            arguments: ["forward", "--remove", localSpec],
            timeout: Self.quickTimeoutSeconds
        )
    }

    // MARK: - Deep Link Launcher & Package Manager

    public func openDeepLink(serial: String, uri: String) async throws -> DevCommandResult {
        let trimmed = uri.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, trimmed.contains("://") || trimmed.contains(":") else {
            throw AdbDeveloperError.invalidDeepLinkUri
        }
        let quoted = Self.shellSingleQuote(trimmed)
        return try await runShell(
            serial: serial,
            command: "am start -a android.intent.action.VIEW -d \(quoted)",
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func listPackages(serial: String, thirdPartyOnly: Bool = true) async throws -> [AdbPackageSummary] {
        let cmd = thirdPartyOnly ? "pm list packages -3" : "pm list packages"
        let res = try await runShell(serial: serial, command: cmd, timeout: Self.shellTimeoutSeconds)
        return AdbPackageSummary.parsePackageList(res.stdout, isThirdParty: thirdPartyOnly)
    }

    public func clearAppData(serial: String, packageName: String) async throws -> DevCommandResult {
        let pkg = try validatedPackage(packageName)
        return try await runShell(serial: serial, command: "pm clear \(pkg)", timeout: Self.quickTimeoutSeconds)
    }

    public func forceStopApp(serial: String, packageName: String) async throws -> DevCommandResult {
        let pkg = try validatedPackage(packageName)
        return try await runShell(serial: serial, command: "am force-stop \(pkg)", timeout: Self.quickTimeoutSeconds)
    }

    public func uninstallApp(serial: String, packageName: String) async throws -> DevCommandResult {
        let pkg = try validatedPackage(packageName)
        return try await executeTimed(
            serial: serial,
            displayCommand: "adb uninstall \(pkg)",
            arguments: ["uninstall", pkg],
            timeout: Self.shellTimeoutSeconds
        )
    }

    // MARK: - Android UI & QA Debug Toggles

    public func readUiDebugState(serial: String) async throws -> AndroidUiDebugState {
        let probeScript = """
        echo "LAYOUT_BOUNDS=$(getprop debug.layout)"
        echo "SHOW_TOUCHES=$(settings get system show_touches)"
        echo "POINTER_LOC=$(settings get system pointer_location)"
        echo "ANIM_SCALE=$(settings get global animator_duration_scale)"
        echo "NIGHT_MODE=$(cmd uimode night 2>/dev/null)"
        echo "STAY_ON=$(settings get global stay_on_while_plugged_in)"
        echo "DEMO_MODE=$(settings get global sysui_demo_allowed)"
        wm size 2>/dev/null
        wm density 2>/dev/null
        """
        let res = try await runShell(serial: serial, command: probeScript, timeout: Self.quickTimeoutSeconds)
        return AndroidUiDebugState.parse(from: res.stdout)
    }

    public func setLayoutBounds(serial: String, enabled: Bool) async throws {
        let flag = enabled ? "true" : "false"
        _ = try await runShell(
            serial: serial,
            command: "setprop debug.layout \(flag) && service call activity 1599295570 >/dev/null 2>&1",
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func setShowTaps(serial: String, enabled: Bool) async throws {
        _ = try await runShell(
            serial: serial,
            command: "settings put system show_touches \(enabled ? "1" : "0")",
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func setPointerLocation(serial: String, enabled: Bool) async throws {
        _ = try await runShell(
            serial: serial,
            command: "settings put system pointer_location \(enabled ? "1" : "0")",
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func setAnimationScale(serial: String, scale: Double) async throws {
        let clamped = max(0.0, min(scale, 5.0))
        let formatted = String(format: "%.1f", clamped)
        let cmd = """
        settings put global window_animation_scale \(formatted) && \
        settings put global transition_animation_scale \(formatted) && \
        settings put global animator_duration_scale \(formatted)
        """
        _ = try await runShell(serial: serial, command: cmd, timeout: Self.quickTimeoutSeconds)
    }

    public func setDarkMode(serial: String, enabled: Bool) async throws {
        _ = try await runShell(
            serial: serial,
            command: "cmd uimode night \(enabled ? "yes" : "no")",
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func setStayAwake(serial: String, enabled: Bool) async throws {
        _ = try await runShell(
            serial: serial,
            command: "svc power stayon \(enabled ? "usb" : "false")",
            timeout: Self.quickTimeoutSeconds
        )
    }

    public func setDemoStatusBar(serial: String, enabled: Bool) async throws {
        let cmd: String
        if enabled {
            cmd = """
            settings put global sysui_demo_allowed 1 && \
            am broadcast -a com.android.systemui.demo -e command enter >/dev/null 2>&1 && \
            am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941 >/dev/null 2>&1 && \
            am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false >/dev/null 2>&1 && \
            am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e mobile show -e datatype none >/dev/null 2>&1 && \
            am broadcast -a com.android.systemui.demo -e command notifications -e visible false >/dev/null 2>&1
            """
        } else {
            cmd = """
            am broadcast -a com.android.systemui.demo -e command exit >/dev/null 2>&1; \
            settings put global sysui_demo_allowed 0
            """
        }
        _ = try await runShell(serial: serial, command: cmd, timeout: Self.quickTimeoutSeconds)
    }

    public func setDisplayOverride(serial: String, width: Int?, height: Int?, dpi: Int?) async throws {
        var commands: [String] = []
        if let width, let height {
            guard (240...7680).contains(width), (240...7680).contains(height) else {
                throw AdbDeveloperError.invalidDisplayOverride
            }
            commands.append("wm size \(width)x\(height)")
        } else if width != nil || height != nil {
            throw AdbDeveloperError.invalidDisplayOverride
        }
        if let dpi {
            guard (120...960).contains(dpi) else {
                throw AdbDeveloperError.invalidDisplayOverride
            }
            commands.append("wm density \(dpi)")
        }
        guard !commands.isEmpty else {
            throw AdbDeveloperError.invalidDisplayOverride
        }
        _ = try await runShell(serial: serial, command: commands.joined(separator: " && "), timeout: Self.quickTimeoutSeconds)
    }

    public func resetDisplayOverride(serial: String) async throws {
        _ = try await runShell(serial: serial, command: "wm size reset && wm density reset", timeout: Self.quickTimeoutSeconds)
    }

    // MARK: - Private Execution Helpers

    private func locateAdbOrThrow() throws -> String {
        guard let adbPath = adbManager.locateAdb() else {
            throw AdbDeveloperError.adbNotFound
        }
        return adbPath
    }

    private func validatedSerial(_ serial: String) throws -> String {
        let clean = serial.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { throw AdbDeveloperError.emptySerial }
        return clean
    }

    private func validatedPackage(_ packageName: String) throws -> String {
        let clean = packageName.trimmingCharacters(in: .whitespacesAndNewlines)
        guard AdbPackageSummary.isValidPackageName(clean) else {
            throw AdbDeveloperError.invalidPackageName(packageName)
        }
        return clean
    }

    private func executeAdb(
        serial: String,
        arguments: [String],
        timeout: Double
    ) async throws -> (exitCode: Int32, stdout: String, stderr: String) {
        let cleanSerial = try validatedSerial(serial)
        let adbPath = try locateAdbOrThrow()
        let fullArgs = ["-s", cleanSerial] + arguments
        let res = try await commandExecutor(adbPath, fullArgs, timeout)
        guard res.exitCode == 0 else {
            throw AdbDeveloperError.commandFailed(
                command: (["adb"] + arguments).joined(separator: " "),
                exitCode: res.exitCode,
                detail: res.stderr.isEmpty ? res.stdout : res.stderr
            )
        }
        return res
    }

    private func executeTimed(
        serial: String,
        displayCommand: String,
        arguments: [String],
        timeout: Double
    ) async throws -> DevCommandResult {
        let cleanSerial = try validatedSerial(serial)
        let adbPath = try locateAdbOrThrow()
        let startNs = DispatchTime.now().uptimeNanoseconds
        let res = try await commandExecutor(adbPath, ["-s", cleanSerial] + arguments, timeout)
        let elapsedMs = Int((DispatchTime.now().uptimeNanoseconds &- startNs) / 1_000_000)
        return DevCommandResult(
            command: displayCommand,
            stdout: res.stdout,
            stderr: res.stderr,
            exitCode: res.exitCode,
            durationMs: elapsedMs
        )
    }

    static func shellSingleQuote(_ value: String) -> String {
        "'" + value.replacingOccurrences(of: "'", with: "'\\''") + "'"
    }

    private static func timestampStamp() -> String {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US_POSIX")
        df.dateFormat = "yyyyMMdd_HHmmss"
        return df.string(from: Date())
    }
}
