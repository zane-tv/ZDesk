import AppKit
import Foundation
import OpalDeskCore
import UniformTypeIdentifiers

// MARK: - AppModel Developer Mode Lifecycle & Actions

extension AppModel {
    func configureDeveloperSubsystem() {
        if preferences.developerModeEnabled {
            syncDeveloperTargetDevice()
            syncDeveloperTelemetryLoop()
        }
    }

    func handleVideoMetricsUpdate(_ metrics: VideoRendererMetrics) {
        videoMetrics = metrics
        if preferences.developerModeEnabled {
            dev.latestAudioMetrics = audioPlayer.telemetrySnapshot()
        }
    }

    public func setDeveloperModeEnabled(_ enabled: Bool) {
        guard preferences.developerModeEnabled != enabled || !enabled else { return }
        preferences.developerModeEnabled = enabled
        if enabled {
            syncDeveloperTargetDevice()
            syncDeveloperTelemetryLoop()
            showToast(OpalL10n.text("dev.toast.enabled"), durationSeconds: 2.5)
        } else {
            dev.terminateAllImmediately()
            dev.isDisplayDevHudExpanded = false
            dev.pendingDestructiveAction = nil
            dev.errorMessage = nil
            showToast(OpalL10n.text("dev.toast.disabled"), durationSeconds: 2.5)
        }
    }

    public var developerReadyDevices: [AdbDevice] {
        discovery.usbDevices.filter(\.isReady)
    }

    public var activeConnectedAdbSerial: String? {
        switch activeConnection?.transport {
        case .wiredUSB(let serial, _), .wirelessADB(let serial, _):
            return serial
        case .wirelessWiFi, nil:
            return activeAdbForward?.serial
        }
    }

    public var resolvedDeveloperSerial: String? {
        let ready = developerReadyDevices
        if let selected = dev.selectedSerial, ready.contains(where: { $0.serial == selected }) {
            return selected
        }
        if let active = activeConnectedAdbSerial, ready.contains(where: { $0.serial == active }) {
            return active
        }
        return ready.first?.serial
    }

    public var resolvedDeveloperDevice: AdbDevice? {
        guard let serial = resolvedDeveloperSerial else { return nil }
        return developerReadyDevices.first { $0.serial == serial }
    }

    public func syncDeveloperTargetDevice() {
        let resolved = resolvedDeveloperSerial
        if dev.selectedSerial != resolved {
            dev.selectedSerial = resolved
        }
    }

    public func selectDeveloperDevice(_ serial: String?) {
        let clean = serial?.trimmingCharacters(in: .whitespacesAndNewlines)
        guard dev.selectedSerial != clean else { return }
        let wasRunningLogcat = dev.isLogcatRunning
        stopDeveloperLogcat()
        dev.selectedSerial = clean
        dev.errorMessage = nil
        dev.reverseRules = []
        dev.forwardRules = []
        dev.packages = []
        dev.foregroundActivity = nil
        dev.uiDebug = AndroidUiDebugState()
        if wasRunningLogcat && clean != nil {
            startDeveloperLogcat()
        }
        refreshCurrentDeveloperSubTab()
    }

    public func refreshCurrentDeveloperSubTab() {
        syncDeveloperTargetDevice()
        switch dev.selectedSubTab {
        case .logcat:
            break
        case .shellAndPorts:
            refreshDeveloperPorts()
        case .appsAndLinks:
            refreshDeveloperForegroundActivity()
            refreshDeveloperPackages()
        case .uiDebug:
            refreshDeveloperUiDebugState()
        case .telemetry:
            recordDeveloperTelemetrySample()
        }
    }

    // MARK: - Live Logcat

    public func startDeveloperLogcat() {
        guard preferences.developerModeEnabled else { return }
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else {
            dev.errorMessage = OpalL10n.text("dev.err.no_device")
            return
        }
        stopDeveloperLogcat()
        dev.errorMessage = nil
        dev.isLogcatPaused = false
        dev.isLogcatRunning = true

        let service = dev.service
        let minLevel = dev.logcatMinLevel
        dev.logcatTask = Task { @MainActor [weak self] in
            let stream = await service.startLogcat(serial: serial, minLevel: minLevel)
            var pendingBatch: [LogcatEntry] = []
            var lastFlush = DispatchTime.now().uptimeNanoseconds

            for await entry in stream {
                guard let self, !Task.isCancelled, self.preferences.developerModeEnabled else { break }
                pendingBatch.append(entry)
                let now = DispatchTime.now().uptimeNanoseconds
                if pendingBatch.count >= 32 || (now &- lastFlush) >= 65_000_000 {
                    self.dev.appendLogcatBatch(pendingBatch)
                    pendingBatch.removeAll(keepingCapacity: true)
                    lastFlush = now
                }
            }
            if let self {
                if !pendingBatch.isEmpty && !Task.isCancelled && self.preferences.developerModeEnabled {
                    self.dev.appendLogcatBatch(pendingBatch)
                }
                self.dev.isLogcatRunning = false
            }
        }
    }

    public func stopDeveloperLogcat() {
        dev.logcatTask?.cancel()
        dev.logcatTask = nil
        dev.isLogcatRunning = false
        dev.service.terminateActiveLogcatImmediately()
    }

    public func clearDeveloperLogcat() {
        dev.logcatEntries.removeAll(keepingCapacity: true)
        guard let serial = resolvedDeveloperSerial else { return }
        let service = dev.service
        Task { @MainActor [weak self] in
            do {
                try await service.clearLogcat(serial: serial)
                self?.showToast(OpalL10n.text("dev.logcat.cleared_toast"), durationSeconds: 2.0)
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func exportDeveloperLogcat() {
        let lines = dev.filteredLogcatEntries.map { $0.formattedLine() }
        let text = lines.joined(separator: "\n")
        let panel = NSSavePanel()
        panel.title = OpalL10n.text("dev.logcat.export_title")
        panel.nameFieldStringValue = "zdesk_logcat_\(Self.developerFileStamp()).log"
        panel.allowedContentTypes = [.plainText]
        panel.canCreateDirectories = true
        if panel.runModal() == .OK, let url = panel.url {
            do {
                try text.write(to: url, atomically: true, encoding: .utf8)
                showToast(
                    OpalL10n.format("dev.toast.saved_fmt", url.lastPathComponent),
                    durationSeconds: 4.5,
                    actionTitle: OpalL10n.text("common.reveal_in_finder"),
                    revealURL: url
                )
            } catch {
                dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func filterLogcatByPackage(_ packageName: String) {
        dev.logcatPackageFilter = packageName
        dev.selectedSubTab = .logcat
        if !dev.isLogcatRunning {
            startDeveloperLogcat()
        }
    }

    // MARK: - ADB Shell & Quick Commands

    public func runDeveloperShellCommand(_ explicitCommand: String? = nil) {
        let command = (explicitCommand ?? dev.shellInput).trimmingCharacters(in: .whitespacesAndNewlines)
        guard !command.isEmpty else { return }
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else {
            dev.errorMessage = OpalL10n.text("dev.err.no_device")
            return
        }
        if explicitCommand == nil {
            dev.shellInput = ""
        }
        if !dev.shellCommandHistory.contains(command) {
            dev.shellCommandHistory.insert(command, at: 0)
            if dev.shellCommandHistory.count > 20 {
                dev.shellCommandHistory.removeLast()
            }
        }
        dev.errorMessage = nil
        dev.isRunningShell = true
        let service = dev.service
        dev.activeCommandTask = Task { @MainActor [weak self] in
            defer { self?.dev.isRunningShell = false }
            do {
                let result = try await service.runShell(serial: serial, command: command)
                self?.dev.recordShellResult(result)
            } catch is CancellationError {
                return
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func runDeveloperQuickCommand(_ kind: DeveloperQuickCommandKind) {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else {
            dev.errorMessage = OpalL10n.text("dev.err.no_device")
            return
        }
        switch kind {
        case .reboot:
            dev.pendingDestructiveAction = .reboot(recovery: false)
            return
        case .rebootRecovery:
            dev.pendingDestructiveAction = .reboot(recovery: true)
            return
        default:
            break
        }

        dev.errorMessage = nil
        dev.isRunningShell = true
        let service = dev.service
        let deviceLabel = resolvedDeveloperDevice?.model ?? ""

        Task { @MainActor [weak self] in
            defer { self?.dev.isRunningShell = false }
            do {
                switch kind {
                case .restartDaemon:
                    let res = try await service.restartZDeskDaemon(serial: serial)
                    self?.dev.recordShellResult(res)
                    self?.showToast(OpalL10n.text("dev.quick.daemon_restarted"))
                case .enableWifiAdb:
                    let res = try await service.enableWifiAdb(serial: serial, port: 5555)
                    self?.dev.recordShellResult(res)
                    self?.showToast(OpalL10n.text("dev.quick.wifi_adb_enabled"))
                case .dumpForegroundActivity:
                    let info = try await service.fetchForegroundActivity(serial: serial)
                    self?.dev.foregroundActivity = info
                    let out = info?.componentName ?? OpalL10n.text("dev.apps.foreground_unknown")
                    self?.dev.recordShellResult(DevCommandResult(
                        command: "dump foreground activity",
                        stdout: out,
                        stderr: "",
                        exitCode: info == nil ? 1 : 0,
                        durationMs: 0
                    ))
                case .screenshotToDesktop:
                    let url = try await service.captureScreenshotToDesktop(serial: serial, deviceLabel: deviceLabel)
                    self?.dev.recordShellResult(DevCommandResult(
                        command: "screencap -> Desktop",
                        stdout: url.path,
                        stderr: "",
                        exitCode: 0,
                        durationMs: 0
                    ))
                    self?.showToast(
                        OpalL10n.format("dev.toast.saved_fmt", url.lastPathComponent),
                        durationSeconds: 5.0,
                        actionTitle: OpalL10n.text("common.reveal_in_finder"),
                        revealURL: url
                    )
                case .reboot, .rebootRecovery:
                    break
                }
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    // MARK: - Port Forward & Reverse Manager

    public func refreshDeveloperPorts() {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else { return }
        dev.isLoadingPorts = true
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            defer { self?.dev.isLoadingPorts = false }
            do {
                async let rev = service.listReverse(serial: serial)
                async let fwd = service.listForward(serial: serial)
                let (reverseList, forwardList) = try await (rev, fwd)
                self?.dev.reverseRules = reverseList
                self?.dev.forwardRules = forwardList
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func addDeveloperPortRule(direction: AdbPortRule.Direction, sourcePort: UInt16, targetPort: UInt16) {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else {
            dev.errorMessage = OpalL10n.text("dev.err.no_device")
            return
        }
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            do {
                switch direction {
                case .reverse:
                    try await service.addReverse(serial: serial, remotePort: sourcePort, localPort: targetPort)
                case .forward:
                    try await service.addForward(serial: serial, localPort: sourcePort, remotePort: targetPort)
                }
                self?.showToast(OpalL10n.format("dev.ports.added_toast_fmt", Int(sourcePort), Int(targetPort)), durationSeconds: 2.2)
                self?.refreshDeveloperPorts()
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func applyDeveloperPortPreset(_ preset: AdbPortPreset) {
        addDeveloperPortRule(direction: .reverse, sourcePort: preset.remotePort, targetPort: preset.localPort)
    }

    public func removeDeveloperPortRule(_ rule: AdbPortRule) {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else { return }
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            do {
                switch rule.direction {
                case .reverse:
                    try await service.removeReverse(serial: serial, remoteSpec: rule.sourceSpec)
                case .forward:
                    try await service.removeForward(serial: serial, localSpec: rule.sourceSpec)
                }
                self?.refreshDeveloperPorts()
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    // MARK: - Deep Links & Package Manager

    public func launchDeveloperDeepLink(_ explicitUri: String? = nil) {
        let uri = (explicitUri ?? dev.deepLinkUri).trimmingCharacters(in: .whitespacesAndNewlines)
        guard !uri.isEmpty else { return }
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else {
            dev.errorMessage = OpalL10n.text("dev.err.no_device")
            return
        }
        if !dev.deepLinkHistory.contains(uri) {
            dev.deepLinkHistory.insert(uri, at: 0)
            if dev.deepLinkHistory.count > 12 { dev.deepLinkHistory.removeLast() }
        }
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            do {
                let res = try await service.openDeepLink(serial: serial, uri: uri)
                self?.dev.recordShellResult(res)
                if res.succeeded {
                    self?.showToast(OpalL10n.text("dev.deeplink.launched_toast"), durationSeconds: 2.2)
                } else {
                    self?.dev.errorMessage = res.combinedOutput
                }
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func refreshDeveloperForegroundActivity() {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else { return }
        dev.isLoadingForeground = true
        let service = dev.service
        Task { @MainActor [weak self] in
            defer { self?.dev.isLoadingForeground = false }
            do {
                self?.dev.foregroundActivity = try await service.fetchForegroundActivity(serial: serial)
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func refreshDeveloperPackages() {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else { return }
        dev.isLoadingPackages = true
        dev.errorMessage = nil
        let thirdPartyOnly = dev.thirdPartyPackagesOnly
        let service = dev.service
        Task { @MainActor [weak self] in
            defer { self?.dev.isLoadingPackages = false }
            do {
                self?.dev.packages = try await service.listPackages(serial: serial, thirdPartyOnly: thirdPartyOnly)
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func forceStopDeveloperPackage(_ packageName: String) {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else { return }
        dev.busyPackageName = packageName
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            defer { self?.dev.busyPackageName = nil }
            do {
                let res = try await service.forceStopApp(serial: serial, packageName: packageName)
                self?.dev.recordShellResult(res)
                self?.showToast(OpalL10n.format("dev.apps.stopped_toast_fmt", packageName), durationSeconds: 2.2)
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    // MARK: - Android UI & QA Debug Toggles

    public func refreshDeveloperUiDebugState() {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else { return }
        dev.isLoadingUiDebug = true
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            defer { self?.dev.isLoadingUiDebug = false }
            do {
                self?.dev.uiDebug = try await service.readUiDebugState(serial: serial)
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    public func setDeveloperLayoutBounds(_ enabled: Bool) {
        applyUiDebugMutation(optimistic: { $0.layoutBounds = enabled }) { service, serial in
            try await service.setLayoutBounds(serial: serial, enabled: enabled)
        }
    }

    public func setDeveloperShowTaps(_ enabled: Bool) {
        applyUiDebugMutation(optimistic: { $0.showTaps = enabled }) { service, serial in
            try await service.setShowTaps(serial: serial, enabled: enabled)
        }
    }

    public func setDeveloperPointerLocation(_ enabled: Bool) {
        applyUiDebugMutation(optimistic: { $0.pointerLocation = enabled }) { service, serial in
            try await service.setPointerLocation(serial: serial, enabled: enabled)
        }
    }

    public func setDeveloperAnimationScale(_ scale: Double) {
        applyUiDebugMutation(optimistic: { $0.animationScale = scale }) { service, serial in
            try await service.setAnimationScale(serial: serial, scale: scale)
        }
    }

    public func setDeveloperDarkMode(_ enabled: Bool) {
        applyUiDebugMutation(optimistic: { $0.darkMode = enabled }) { service, serial in
            try await service.setDarkMode(serial: serial, enabled: enabled)
        }
    }

    public func setDeveloperStayAwake(_ enabled: Bool) {
        applyUiDebugMutation(optimistic: { $0.stayAwake = enabled }) { service, serial in
            try await service.setStayAwake(serial: serial, enabled: enabled)
        }
    }

    public func setDeveloperDemoStatusBar(_ enabled: Bool) {
        applyUiDebugMutation(optimistic: { $0.demoStatusBar = enabled }) { service, serial in
            try await service.setDemoStatusBar(serial: serial, enabled: enabled)
        }
    }

    public func applyDeveloperDisplayOverride(width: Int? = nil, height: Int? = nil, dpi: Int? = nil) {
        let w = width ?? Int(dev.overrideWidthText.trimmingCharacters(in: .whitespacesAndNewlines))
        let h = height ?? Int(dev.overrideHeightText.trimmingCharacters(in: .whitespacesAndNewlines))
        let d = dpi ?? Int(dev.overrideDpiText.trimmingCharacters(in: .whitespacesAndNewlines))
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else {
            dev.errorMessage = OpalL10n.text("dev.err.no_device")
            return
        }
        dev.isApplyingUiDebug = true
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            defer { self?.dev.isApplyingUiDebug = false }
            do {
                try await service.setDisplayOverride(serial: serial, width: w, height: h, dpi: d)
                self?.dev.uiDebug = try await service.readUiDebugState(serial: serial)
                self?.showToast(OpalL10n.text("dev.ui.override_applied_toast"), durationSeconds: 2.2)
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    private func applyUiDebugMutation(
        optimistic: (inout AndroidUiDebugState) -> Void,
        operation: @escaping @Sendable (AdbDeveloperService, String) async throws -> Void
    ) {
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else {
            dev.errorMessage = OpalL10n.text("dev.err.no_device")
            return
        }
        let previous = dev.uiDebug
        optimistic(&dev.uiDebug)
        dev.isApplyingUiDebug = true
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            defer { self?.dev.isApplyingUiDebug = false }
            do {
                try await operation(service, serial)
            } catch {
                self?.dev.uiDebug = previous
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    // MARK: - Destructive Confirmation Executor

    public func confirmPendingDeveloperDestructiveAction() {
        guard let action = dev.pendingDestructiveAction else { return }
        dev.pendingDestructiveAction = nil
        syncDeveloperTargetDevice()
        guard let serial = resolvedDeveloperSerial else {
            dev.errorMessage = OpalL10n.text("dev.err.no_device")
            return
        }
        dev.errorMessage = nil
        let service = dev.service
        Task { @MainActor [weak self] in
            do {
                switch action {
                case .clearAppData(let pkg):
                    self?.dev.busyPackageName = pkg
                    defer { self?.dev.busyPackageName = nil }
                    let res = try await service.clearAppData(serial: serial, packageName: pkg)
                    self?.dev.recordShellResult(res)
                    self?.showToast(OpalL10n.format("dev.apps.cleared_toast_fmt", pkg), durationSeconds: 2.5)
                case .uninstallApp(let pkg):
                    self?.dev.busyPackageName = pkg
                    defer { self?.dev.busyPackageName = nil }
                    let res = try await service.uninstallApp(serial: serial, packageName: pkg)
                    self?.dev.recordShellResult(res)
                    self?.showToast(OpalL10n.format("dev.apps.uninstalled_toast_fmt", pkg), durationSeconds: 2.5)
                    self?.refreshDeveloperPackages()
                case .reboot(let recovery):
                    let res = try await service.reboot(serial: serial, recovery: recovery)
                    self?.dev.recordShellResult(res)
                    self?.stopDeveloperLogcat()
                    self?.showToast(OpalL10n.text("dev.quick.reboot_sent_toast"), durationSeconds: 2.5)
                case .resetDisplayOverride:
                    self?.dev.isApplyingUiDebug = true
                    defer { self?.dev.isApplyingUiDebug = false }
                    try await service.resetDisplayOverride(serial: serial)
                    self?.dev.uiDebug = try await service.readUiDebugState(serial: serial)
                    self?.dev.overrideWidthText = ""
                    self?.dev.overrideHeightText = ""
                    self?.dev.overrideDpiText = ""
                    self?.showToast(OpalL10n.text("dev.ui.override_reset_toast"), durationSeconds: 2.2)
                }
            } catch {
                self?.dev.errorMessage = error.localizedDescription
            }
        }
    }

    // MARK: - Live Telemetry Sampling & Diagnostics Bundle Export

    public func syncDeveloperTelemetryLoop() {
        dev.telemetryTask?.cancel()
        dev.telemetryTask = nil

        guard preferences.developerModeEnabled && isAuthenticated else {
            dev.lastTelemetryDroppedFrames = 0
            return
        }

        dev.lastTelemetryDroppedFrames = videoMetrics.droppedFrames
        recordDeveloperTelemetrySample()

        dev.telemetryTask = Task { @MainActor [weak self] in
            while !Task.isCancelled {
                do { try await Task.sleep(for: .seconds(1)) } catch { return }
                guard let self, self.preferences.developerModeEnabled, self.isAuthenticated else { return }
                self.recordDeveloperTelemetrySample()
            }
        }
    }

    public func recordDeveloperTelemetrySample() {
        let audio = audioPlayer.telemetrySnapshot()
        dev.latestAudioMetrics = audio
        guard isAuthenticated else { return }

        let totalDropped = videoMetrics.droppedFrames
        let delta = totalDropped >= dev.lastTelemetryDroppedFrames
            ? (totalDropped - dev.lastTelemetryDroppedFrames)
            : totalDropped
        dev.lastTelemetryDroppedFrames = totalDropped

        let codecName = videoMetrics.codec?.displayName ?? preferences.preferredCodec.displayName
        let sample = StreamTelemetrySample(
            fps: videoMetrics.currentFPS,
            bitrateMbps: videoMetrics.bitrateKbps / 1000.0,
            rttMs: rttMs,
            droppedFrames: totalDropped,
            droppedFramesDelta: delta,
            audioBufferedPackets: audio.bufferedPackets,
            audioPrebuffering: audio.isPrebuffering,
            audioUnderruns: audio.underrunCount,
            videoWidth: currentVideoWidth,
            videoHeight: currentVideoHeight,
            codecName: codecName
        )
        dev.telemetryHistory.append(sample)
    }

    public func exportDeveloperDiagnosticsBundle() {
        var sections: [String] = []
        sections.append("=== ZDesk Developer Diagnostics Bundle ===")
        sections.append("Version: \(appVersionString)")
        sections.append("Host: \(macDeviceSummary)")
        let ctx = currentDiagnosticContext()
        sections.append("Connection: \(ctx.connectionSummary) (\(ctx.transportSummary))")
        sections.append("Video: \(ctx.videoSummary)")
        sections.append("Popouts: \(ctx.popoutSummary)")
        sections.append("Discovery: \(ctx.discoverySummary)")
        sections.append("")
        sections.append("--- Stream Telemetry (60-Sample Ring Buffer) ---")
        sections.append(dev.telemetryHistory.exportTelemetryTable())
        sections.append("")
        sections.append("--- Active ADB Port Rules ---")
        for r in dev.reverseRules {
            sections.append("REVERSE \(r.sourceSpec) -> \(r.targetSpec)")
        }
        for f in dev.forwardRules {
            sections.append("FORWARD \(f.sourceSpec) -> \(f.targetSpec)")
        }
        sections.append("")
        sections.append("--- Recent ZDesk Client Logs ---")
        for entry in logEntries.suffix(150) {
            sections.append(entry.formatLine())
        }
        if !dev.logcatEntries.isEmpty {
            sections.append("")
            sections.append("--- Recent ADB Logcat Tail (up to 200 lines) ---")
            for entry in dev.logcatEntries.suffix(200) {
                sections.append(entry.formattedLine())
            }
        }

        let content = sections.joined(separator: "\n")
        let panel = NSSavePanel()
        panel.title = OpalL10n.text("dev.telemetry.export_title")
        panel.nameFieldStringValue = "zdesk_dev_diagnostics_\(Self.developerFileStamp()).txt"
        panel.allowedContentTypes = [.plainText]
        panel.canCreateDirectories = true
        if panel.runModal() == .OK, let url = panel.url {
            do {
                try content.write(to: url, atomically: true, encoding: .utf8)
                showToast(
                    OpalL10n.format("dev.toast.saved_fmt", url.lastPathComponent),
                    durationSeconds: 5.0,
                    actionTitle: OpalL10n.text("common.reveal_in_finder"),
                    revealURL: url
                )
            } catch {
                dev.errorMessage = error.localizedDescription
            }
        }
    }

    private static func developerFileStamp() -> String {
        let df = DateFormatter()
        df.locale = Locale(identifier: "en_US_POSIX")
        df.dateFormat = "yyyyMMdd_HHmmss"
        return df.string(from: Date())
    }
}
