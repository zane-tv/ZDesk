import Foundation

// MARK: - Logcat Models

public enum LogcatLevel: String, CaseIterable, Sendable, Equatable, Hashable, Comparable, Identifiable {
    case verbose = "V"
    case debug = "D"
    case info = "I"
    case warn = "W"
    case error = "E"
    case fatal = "F"

    public var id: String { rawValue }

    public var rank: Int {
        switch self {
        case .verbose: return 0
        case .debug: return 1
        case .info: return 2
        case .warn: return 3
        case .error: return 4
        case .fatal: return 5
        }
    }

    public static func < (lhs: LogcatLevel, rhs: LogcatLevel) -> Bool {
        lhs.rank < rhs.rank
    }

    public init?(priorityChar: Character) {
        switch String(priorityChar).uppercased() {
        case "V": self = .verbose
        case "D": self = .debug
        case "I": self = .info
        case "W": self = .warn
        case "E": self = .error
        case "F", "A", "S": self = .fatal
        default: return nil
        }
    }

    public var shortCode: String { rawValue }

    public var adbPriorityFilter: String { "*:\(rawValue)" }

    public var displayName: String {
        switch self {
        case .verbose: return OpalL10n.text("dev.logcat.level.verbose")
        case .debug: return OpalL10n.text("dev.logcat.level.debug")
        case .info: return OpalL10n.text("dev.logcat.level.info")
        case .warn: return OpalL10n.text("dev.logcat.level.warn")
        case .error: return OpalL10n.text("dev.logcat.level.error")
        case .fatal: return OpalL10n.text("dev.logcat.level.fatal")
        }
    }
}

public struct LogcatEntry: Sendable, Equatable, Identifiable {
    public let id: UInt64
    public let timestamp: String
    public let pid: Int
    public let tid: Int
    public let level: LogcatLevel
    public let tag: String
    public let message: String
    public let rawLine: String

    public init(
        id: UInt64 = 0,
        timestamp: String,
        pid: Int,
        tid: Int,
        level: LogcatLevel,
        tag: String,
        message: String,
        rawLine: String = ""
    ) {
        self.id = id
        self.timestamp = timestamp
        self.pid = pid
        self.tid = tid
        self.level = level
        self.tag = tag
        self.message = message
        self.rawLine = rawLine.isEmpty ? "\(timestamp) \(pid) \(tid) \(level.rawValue) \(tag): \(message)" : rawLine
    }

    public func formattedLine() -> String {
        "\(timestamp) \(pid)/\(tid) \(level.rawValue)/\(tag): \(message)"
    }

    /// Parses a single `adb logcat -v threadtime` line:
    /// `04-12 18:45:10.123  1234  5678 D ActivityManager: Start proc com.example`
    public static func parseThreadtime(_ line: String, id: UInt64 = 0) -> LogcatEntry? {
        let trimmed = line.trimmingCharacters(in: CharacterSet.newlines)
        guard !trimmed.isEmpty, !trimmed.hasPrefix("--------- ") else {
            return nil
        }

        // Tokenize the 5 fixed leading whitespace-delimited columns: date, time, pid, tid, priority.
        var cursor = trimmed.startIndex
        let end = trimmed.endIndex

        func nextToken() -> Substring? {
            while cursor < end && trimmed[cursor].isWhitespace {
                cursor = trimmed.index(after: cursor)
            }
            guard cursor < end else { return nil }
            let start = cursor
            while cursor < end && !trimmed[cursor].isWhitespace {
                cursor = trimmed.index(after: cursor)
            }
            return trimmed[start..<cursor]
        }

        guard let dateTok = nextToken(),
              let timeTok = nextToken(),
              let pidTok = nextToken(),
              let tidTok = nextToken(),
              let levelTok = nextToken(),
              dateTok.contains("-"),
              timeTok.contains(":"),
              let pid = Int(pidTok),
              let tid = Int(tidTok),
              levelTok.count == 1,
              let priorityChar = levelTok.first,
              let level = LogcatLevel(priorityChar: priorityChar)
        else {
            return nil
        }

        while cursor < end && trimmed[cursor].isWhitespace {
            cursor = trimmed.index(after: cursor)
        }

        let remainder = trimmed[cursor..<end]
        let tag: String
        let message: String

        if let colonIndex = remainder.firstIndex(of: ":") {
            tag = remainder[..<colonIndex].trimmingCharacters(in: .whitespaces)
            var msgStart = remainder.index(after: colonIndex)
            if msgStart < remainder.endIndex && remainder[msgStart] == " " {
                msgStart = remainder.index(after: msgStart)
            }
            message = String(remainder[msgStart...])
        } else {
            tag = ""
            message = String(remainder)
        }

        return LogcatEntry(
            id: id,
            timestamp: "\(dateTok) \(timeTok)",
            pid: pid,
            tid: tid,
            level: level,
            tag: tag,
            message: message,
            rawLine: trimmed
        )
    }
}

// MARK: - ADB Port Forward / Reverse Models

public struct AdbPortRule: Sendable, Equatable, Identifiable, Hashable {
    public enum Direction: String, Sendable, Equatable, Hashable, CaseIterable {
        case reverse
        case forward
    }

    public let id: String
    public let direction: Direction
    public let serial: String
    public let sourceSpec: String
    public let targetSpec: String

    public init(
        direction: Direction,
        serial: String,
        sourceSpec: String,
        targetSpec: String
    ) {
        self.direction = direction
        self.serial = serial
        self.sourceSpec = sourceSpec
        self.targetSpec = targetSpec
        self.id = "\(direction.rawValue):\(serial):\(sourceSpec)->\(targetSpec)"
    }

    /// Parses `adb reverse --list` or `adb forward --list` output cleanly, preserving wireless mDNS serials with spaces.
    public static func parsePortRules(
        _ output: String,
        direction: Direction,
        defaultSerial: String = "",
        filterSerial: String? = nil
    ) -> [AdbPortRule] {
        var rules: [AdbPortRule] = []
        var seen = Set<String>()

        for rawLine in output.split(whereSeparator: \.isNewline) {
            let line = rawLine.trimmingCharacters(in: .whitespaces)
            guard !line.isEmpty, !line.hasPrefix("*") else { continue }

            let tokens = line.split(omittingEmptySubsequences: true, whereSeparator: \.isWhitespace)
            guard tokens.count >= 2 else { continue }

            let targetSpec = String(tokens[tokens.count - 1])
            let sourceSpec = String(tokens[tokens.count - 2])

            let rawSerial: String
            if tokens.count >= 3 {
                let prefixEnd = tokens[tokens.count - 2].startIndex
                rawSerial = String(line[line.startIndex..<prefixEnd]).trimmingCharacters(in: .whitespaces)
            } else {
                rawSerial = defaultSerial
            }

            if let filterSerial, !filterSerial.isEmpty, direction == .forward {
                guard rawSerial == filterSerial else { continue }
            }

            let resolvedSerial: String
            if direction == .reverse, !defaultSerial.isEmpty,
               (rawSerial.isEmpty || rawSerial == "(reverse)" || rawSerial == "UsbFfs" || rawSerial.hasPrefix("host-"))
            {
                resolvedSerial = defaultSerial
            } else {
                resolvedSerial = rawSerial.isEmpty ? defaultSerial : rawSerial
            }

            let rule = AdbPortRule(
                direction: direction,
                serial: resolvedSerial,
                sourceSpec: sourceSpec,
                targetSpec: targetSpec
            )
            if seen.insert(rule.id).inserted {
                rules.append(rule)
            }
        }
        return rules
    }
}

public struct AdbPortPreset: Sendable, Equatable, Identifiable {
    public let id: String
    public let title: String
    public let remotePort: UInt16
    public let localPort: UInt16

    public init(id: String, title: String, remotePort: UInt16, localPort: UInt16) {
        self.id = id
        self.title = title
        self.remotePort = remotePort
        self.localPort = localPort
    }

    public static let reversePresets: [AdbPortPreset] = [
        AdbPortPreset(id: "metro", title: "Metro 8081", remotePort: 8081, localPort: 8081),
        AdbPortPreset(id: "vite", title: "Vite 5173", remotePort: 5173, localPort: 5173),
        AdbPortPreset(id: "nextjs", title: "Next.js 3000", remotePort: 3000, localPort: 3000),
        AdbPortPreset(id: "local-api", title: "Local API 8080", remotePort: 8080, localPort: 8080),
        AdbPortPreset(id: "devtools", title: "DevTools 9100", remotePort: 9100, localPort: 9100),
    ]
}

// MARK: - Package & Foreground Activity Models

public struct AdbPackageSummary: Sendable, Equatable, Identifiable, Hashable {
    public var id: String { packageName }
    public let packageName: String
    public let apkPath: String?
    public let isThirdParty: Bool

    public init(packageName: String, apkPath: String? = nil, isThirdParty: Bool = true) {
        self.packageName = packageName
        self.apkPath = apkPath
        self.isThirdParty = isThirdParty
    }

    public static func isValidPackageName(_ name: String) -> Bool {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, trimmed.count <= 200, trimmed.contains(".") else { return false }
        let allowed = CharacterSet(charactersIn: "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789._-")
        return trimmed.unicodeScalars.allSatisfy { allowed.contains($0) }
    }

    /// Parses `pm list packages` or `pm list packages -f` output.
    public static func parsePackageList(_ output: String, isThirdParty: Bool) -> [AdbPackageSummary] {
        var result: [AdbPackageSummary] = []
        var seen = Set<String>()

        for rawLine in output.split(whereSeparator: \.isNewline) {
            let line = rawLine.trimmingCharacters(in: .whitespacesAndNewlines)
            guard line.hasPrefix("package:") else { continue }
            let body = String(line.dropFirst("package:".count))
            let pkgName: String
            let apkPath: String?
            if let eqIdx = body.lastIndex(of: "=") {
                apkPath = String(body[..<eqIdx])
                pkgName = String(body[body.index(after: eqIdx)...]).trimmingCharacters(in: .whitespaces)
            } else {
                apkPath = nil
                pkgName = body.trimmingCharacters(in: .whitespaces)
            }
            guard !pkgName.isEmpty, seen.insert(pkgName).inserted else { continue }
            result.append(AdbPackageSummary(packageName: pkgName, apkPath: apkPath, isThirdParty: isThirdParty))
        }

        return result.sorted { $0.packageName.localizedCaseInsensitiveCompare($1.packageName) == .orderedAscending }
    }
}

public struct ForegroundActivityInfo: Sendable, Equatable {
    public let packageName: String
    public let activityName: String
    public let rawLine: String

    public init(packageName: String, activityName: String, rawLine: String = "") {
        self.packageName = packageName
        self.activityName = activityName
        self.rawLine = rawLine
    }

    public var componentName: String {
        "\(packageName)/\(activityName)"
    }

    /// Extracts the foreground resumed or focused Android activity from `dumpsys activity activities` / `dumpsys window` output.
    public static func parseForegroundActivity(from dumpsysOutput: String) -> ForegroundActivityInfo? {
        let lines = dumpsysOutput.split(whereSeparator: \.isNewline).map {
            $0.trimmingCharacters(in: .whitespacesAndNewlines)
        }
        let priorityMarkers = [
            "topResumedActivity",
            "mResumedActivity",
            "ResumedActivity",
            "mCurrentFocus",
            "mFocusedApp",
        ]

        for marker in priorityMarkers {
            for line in lines where line.contains(marker) {
                if let info = extractComponent(from: line) {
                    return info
                }
            }
        }

        for line in lines where line.contains("ActivityRecord{") || line.contains("Window{") {
            if let info = extractComponent(from: line) {
                return info
            }
        }
        return nil
    }

    private static func extractComponent(from line: String) -> ForegroundActivityInfo? {
        let trimmedChars = CharacterSet(charactersIn: "{}(),;=:")
        for rawToken in line.split(whereSeparator: \.isWhitespace) {
            let token = String(rawToken).trimmingCharacters(in: trimmedChars)
            guard let slash = token.firstIndex(of: "/") else { continue }
            let pkg = String(token[..<slash])
            let act = String(token[token.index(after: slash)...])
            guard AdbPackageSummary.isValidPackageName(pkg), !act.isEmpty else { continue }
            // Ignore non-activity descriptors like "u0" or filesystem paths.
            guard !pkg.hasPrefix("/"), !act.contains("/") else { continue }
            return ForegroundActivityInfo(packageName: pkg, activityName: act, rawLine: line)
        }
        return nil
    }
}

// MARK: - Android UI & QA Debug State

public struct AndroidUiDebugState: Sendable, Equatable {
    public var layoutBounds: Bool
    public var showTaps: Bool
    public var pointerLocation: Bool
    public var animationScale: Double
    public var darkMode: Bool
    public var stayAwake: Bool
    public var demoStatusBar: Bool
    public var overrideSize: String?
    public var overrideDensity: Int?
    public var physicalSize: String?
    public var physicalDensity: Int?

    public init(
        layoutBounds: Bool = false,
        showTaps: Bool = false,
        pointerLocation: Bool = false,
        animationScale: Double = 1.0,
        darkMode: Bool = false,
        stayAwake: Bool = false,
        demoStatusBar: Bool = false,
        overrideSize: String? = nil,
        overrideDensity: Int? = nil,
        physicalSize: String? = nil,
        physicalDensity: Int? = nil
    ) {
        self.layoutBounds = layoutBounds
        self.showTaps = showTaps
        self.pointerLocation = pointerLocation
        self.animationScale = animationScale
        self.darkMode = darkMode
        self.stayAwake = stayAwake
        self.demoStatusBar = demoStatusBar
        self.overrideSize = overrideSize
        self.overrideDensity = overrideDensity
        self.physicalSize = physicalSize
        self.physicalDensity = physicalDensity
    }

    public static func parse(from combinedShellOutput: String) -> AndroidUiDebugState {
        var state = AndroidUiDebugState()

        for rawLine in combinedShellOutput.split(whereSeparator: \.isNewline) {
            let line = rawLine.trimmingCharacters(in: .whitespacesAndNewlines)
            guard !line.isEmpty else { continue }

            if let val = valueAfterPrefix(line, prefix: "LAYOUT_BOUNDS=") {
                state.layoutBounds = (val.lowercased() == "true" || val == "1")
            } else if let val = valueAfterPrefix(line, prefix: "SHOW_TOUCHES=") {
                state.showTaps = (val == "1" || val.lowercased() == "true")
            } else if let val = valueAfterPrefix(line, prefix: "POINTER_LOC=") {
                state.pointerLocation = (val == "1" || val.lowercased() == "true")
            } else if let val = valueAfterPrefix(line, prefix: "ANIM_SCALE=") {
                if let parsed = Double(val), parsed.isFinite, parsed >= 0 {
                    state.animationScale = parsed
                } else {
                    state.animationScale = 1.0
                }
            } else if let val = valueAfterPrefix(line, prefix: "NIGHT_MODE=") {
                let lower = val.lowercased()
                state.darkMode = lower.contains("yes") || lower == "2" || lower == "true"
            } else if let val = valueAfterPrefix(line, prefix: "STAY_ON=") {
                if let intVal = Int(val) {
                    state.stayAwake = intVal != 0
                } else {
                    state.stayAwake = (val.lowercased() == "true")
                }
            } else if let val = valueAfterPrefix(line, prefix: "DEMO_MODE=") {
                state.demoStatusBar = (val == "1" || val.lowercased() == "true")
            } else if let val = valueAfterPrefix(line, prefix: "Physical size:") {
                state.physicalSize = val.isEmpty ? nil : val
            } else if let val = valueAfterPrefix(line, prefix: "Override size:") {
                state.overrideSize = val.isEmpty ? nil : val
            } else if let val = valueAfterPrefix(line, prefix: "Physical density:") {
                state.physicalDensity = Int(val)
            } else if let val = valueAfterPrefix(line, prefix: "Override density:") {
                state.overrideDensity = Int(val)
            }
        }

        return state
    }

    private static func valueAfterPrefix(_ line: String, prefix: String) -> String? {
        guard line.hasPrefix(prefix) else { return nil }
        return line.dropFirst(prefix.count).trimmingCharacters(in: .whitespacesAndNewlines)
    }
}

// MARK: - Shell Command Result

public struct DevCommandResult: Sendable, Equatable, Identifiable {
    public let id: UUID
    public let timestamp: Date
    public let command: String
    public let stdout: String
    public let stderr: String
    public let exitCode: Int32
    public let durationMs: Int

    public init(
        id: UUID = UUID(),
        timestamp: Date = Date(),
        command: String,
        stdout: String,
        stderr: String,
        exitCode: Int32,
        durationMs: Int
    ) {
        self.id = id
        self.timestamp = timestamp
        self.command = command
        self.stdout = stdout
        self.stderr = stderr
        self.exitCode = exitCode
        self.durationMs = max(0, durationMs)
    }

    public var succeeded: Bool { exitCode == 0 }

    public var combinedOutput: String {
        let out = stdout.trimmingCharacters(in: .whitespacesAndNewlines)
        let err = stderr.trimmingCharacters(in: .whitespacesAndNewlines)
        switch (out.isEmpty, err.isEmpty) {
        case (false, false): return "\(out)\n\(err)"
        case (false, true): return out
        case (true, false): return err
        case (true, true): return ""
        }
    }
}

// MARK: - Live Stream Telemetry Ring Buffer

public struct StreamTelemetrySample: Sendable, Equatable, Identifiable {
    public let id: UUID
    public let timestamp: Date
    public let fps: Double
    public let bitrateMbps: Double
    public let rttMs: Double
    public let droppedFrames: UInt64
    public let droppedFramesDelta: UInt64
    public let audioBufferedPackets: Int
    public let audioPrebuffering: Bool
    public let audioUnderruns: UInt64
    public let videoWidth: Int
    public let videoHeight: Int
    public let codecName: String

    public init(
        id: UUID = UUID(),
        timestamp: Date = Date(),
        fps: Double,
        bitrateMbps: Double,
        rttMs: Double,
        droppedFrames: UInt64,
        droppedFramesDelta: UInt64 = 0,
        audioBufferedPackets: Int = 0,
        audioPrebuffering: Bool = false,
        audioUnderruns: UInt64 = 0,
        videoWidth: Int = 0,
        videoHeight: Int = 0,
        codecName: String = ""
    ) {
        self.id = id
        self.timestamp = timestamp
        self.fps = max(0, fps)
        self.bitrateMbps = max(0, bitrateMbps)
        self.rttMs = max(0, rttMs)
        self.droppedFrames = droppedFrames
        self.droppedFramesDelta = droppedFramesDelta
        self.audioBufferedPackets = max(0, audioBufferedPackets)
        self.audioPrebuffering = audioPrebuffering
        self.audioUnderruns = audioUnderruns
        self.videoWidth = max(0, videoWidth)
        self.videoHeight = max(0, videoHeight)
        self.codecName = codecName
    }
}

public struct StreamTelemetryHistory: Sendable, Equatable {
    public static let defaultCapacity: Int = 60

    public let capacity: Int
    public private(set) var samples: [StreamTelemetrySample] = []

    public init(capacity: Int = StreamTelemetryHistory.defaultCapacity) {
        self.capacity = max(1, capacity)
    }

    public var isEmpty: Bool { samples.isEmpty }
    public var count: Int { samples.count }
    public var latest: StreamTelemetrySample? { samples.last }

    public mutating func append(_ sample: StreamTelemetrySample) {
        if samples.count >= capacity {
            samples.removeFirst(samples.count - capacity + 1)
        }
        samples.append(sample)
    }

    public mutating func clear() {
        samples.removeAll(keepingCapacity: true)
    }

    public var averageFPS: Double {
        guard !samples.isEmpty else { return 0 }
        return samples.reduce(0.0) { $0 + $1.fps } / Double(samples.count)
    }

    public var averageBitrateMbps: Double {
        guard !samples.isEmpty else { return 0 }
        return samples.reduce(0.0) { $0 + $1.bitrateMbps } / Double(samples.count)
    }

    public var averageRttMs: Double {
        guard !samples.isEmpty else { return 0 }
        return samples.reduce(0.0) { $0 + $1.rttMs } / Double(samples.count)
    }

    public var peakRttMs: Double {
        samples.map(\.rttMs).max() ?? 0
    }

    public var totalDroppedFrames: UInt64 {
        samples.last?.droppedFrames ?? 0
    }

    public var totalAudioUnderruns: UInt64 {
        samples.last?.audioUnderruns ?? 0
    }

    public func exportTelemetryTable() -> String {
        var lines: [String] = []
        lines.append("samples=\(samples.count)/\(capacity) avg_fps=\(String(format: "%.1f", averageFPS)) avg_mbps=\(String(format: "%.2f", averageBitrateMbps)) avg_rtt_ms=\(String(format: "%.1f", averageRttMs)) peak_rtt_ms=\(String(format: "%.1f", peakRttMs)) dropped=\(totalDroppedFrames) audio_underruns=\(totalAudioUnderruns)")
        lines.append("timestamp,fps,bitrate_mbps,rtt_ms,dropped_total,dropped_delta,audio_buf_pkts,audio_prebuf,audio_underruns,resolution,codec")
        let df = ISO8601DateFormatter()
        for s in samples {
            lines.append("\(df.string(from: s.timestamp)),\(String(format: "%.1f", s.fps)),\(String(format: "%.2f", s.bitrateMbps)),\(String(format: "%.1f", s.rttMs)),\(s.droppedFrames),\(s.droppedFramesDelta),\(s.audioBufferedPackets),\(s.audioPrebuffering ? 1 : 0),\(s.audioUnderruns),\(s.videoWidth)x\(s.videoHeight),\(s.codecName)")
        }
        return lines.joined(separator: "\n")
    }
}
