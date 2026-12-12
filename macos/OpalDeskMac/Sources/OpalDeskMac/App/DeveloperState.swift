import Foundation
import Observation
import OpalDeskCore

public enum DeveloperSubTab: String, CaseIterable, Identifiable, Sendable {
    case logcat
    case shellAndPorts
    case appsAndLinks
    case uiDebug
    case telemetry

    public var id: String { rawValue }

    public var title: String {
        switch self {
        case .logcat: return OpalL10n.text("dev.tab.logcat")
        case .shellAndPorts: return OpalL10n.text("dev.tab.shell_ports")
        case .appsAndLinks: return OpalL10n.text("dev.tab.apps_links")
        case .uiDebug: return OpalL10n.text("dev.tab.ui_debug")
        case .telemetry: return OpalL10n.text("dev.tab.telemetry")
        }
    }

    public var icon: String {
        switch self {
        case .logcat: return "text.alignleft"
        case .shellAndPorts: return "terminal.fill"
        case .appsAndLinks: return "app.badge.checkmark"
        case .uiDebug: return "square.dashed.inset.filled"
        case .telemetry: return "chart.xyaxis.line"
        }
    }
}

public enum DeveloperDestructiveAction: Identifiable, Equatable {
    case clearAppData(packageName: String)
    case uninstallApp(packageName: String)
    case reboot(recovery: Bool)
    case resetDisplayOverride

    public var id: String {
        switch self {
        case .clearAppData(let pkg): return "clear:\(pkg)"
        case .uninstallApp(let pkg): return "uninstall:\(pkg)"
        case .reboot(let rec): return rec ? "reboot:recovery" : "reboot:normal"
        case .resetDisplayOverride: return "reset:display"
        }
    }

    public var dialogTitle: String {
        switch self {
        case .clearAppData(let pkg):
            return OpalL10n.format("dev.confirm.clear_data_title_fmt", pkg)
        case .uninstallApp(let pkg):
            return OpalL10n.format("dev.confirm.uninstall_title_fmt", pkg)
        case .reboot(let recovery):
            return recovery ? OpalL10n.text("dev.confirm.reboot_recovery_title") : OpalL10n.text("dev.confirm.reboot_title")
        case .resetDisplayOverride:
            return OpalL10n.text("dev.confirm.reset_display_title")
        }
    }

    public var dialogMessage: String {
        switch self {
        case .clearAppData: return OpalL10n.text("dev.confirm.clear_data_msg")
        case .uninstallApp: return OpalL10n.text("dev.confirm.uninstall_msg")
        case .reboot(let recovery):
            return recovery ? OpalL10n.text("dev.confirm.reboot_recovery_msg") : OpalL10n.text("dev.confirm.reboot_msg")
        case .resetDisplayOverride: return OpalL10n.text("dev.confirm.reset_display_msg")
        }
    }

    public var confirmButtonTitle: String {
        switch self {
        case .clearAppData: return OpalL10n.text("dev.apps.clear_data")
        case .uninstallApp: return OpalL10n.text("dev.apps.uninstall")
        case .reboot(let recovery):
            return recovery ? OpalL10n.text("dev.quick.reboot_recovery") : OpalL10n.text("dev.quick.reboot")
        case .resetDisplayOverride: return OpalL10n.text("dev.ui.reset_override")
        }
    }
}

public enum DeveloperQuickCommandKind: Sendable {
    case restartDaemon
    case enableWifiAdb
    case dumpForegroundActivity
    case screenshotToDesktop
    case reboot
    case rebootRecovery
}

@MainActor
@Observable
public final class DeveloperState {
    public static let maxLogcatEntries = 2_000
    public static let maxShellHistory = 40

    public let service: AdbDeveloperService

    public var selectedSubTab: DeveloperSubTab = .logcat
    public var selectedSerial: String?
    public var revealPrivateSerials: Bool = false
    public var isDisplayDevHudExpanded: Bool = false

    // Logcat state
    public var logcatEntries: [LogcatEntry] = []
    public var isLogcatRunning: Bool = false
    public var isLogcatPaused: Bool = false
    public var logcatMinLevel: LogcatLevel = .verbose
    public var logcatPackageFilter: String = ""
    public var logcatKeywordFilter: String = ""
    public var logcatAutoScroll: Bool = true

    // Shell & Ports state
    public var shellInput: String = ""
    public var isRunningShell: Bool = false
    public var shellHistory: [DevCommandResult] = []
    public var shellCommandHistory: [String] = []
    public var reverseRules: [AdbPortRule] = []
    public var forwardRules: [AdbPortRule] = []
    public var isLoadingPorts: Bool = false

    // Apps & Deep Links state
    public var deepLinkUri: String = ""
    public var deepLinkHistory: [String] = []
    public var foregroundActivity: ForegroundActivityInfo?
    public var isLoadingForeground: Bool = false
    public var packages: [AdbPackageSummary] = []
    public var thirdPartyPackagesOnly: Bool = true
    public var packageSearchQuery: String = ""
    public var isLoadingPackages: Bool = false
    public var busyPackageName: String?

    // UI Debug state
    public var uiDebug: AndroidUiDebugState = AndroidUiDebugState()
    public var isLoadingUiDebug: Bool = false
    public var isApplyingUiDebug: Bool = false
    public var overrideWidthText: String = ""
    public var overrideHeightText: String = ""
    public var overrideDpiText: String = ""

    // Telemetry state
    public var telemetryHistory: StreamTelemetryHistory = StreamTelemetryHistory(capacity: StreamTelemetryHistory.defaultCapacity)
    public var latestAudioMetrics: AudioStreamMetrics = AudioStreamMetrics()

    // Status & Safety confirmations
    public var pendingDestructiveAction: DeveloperDestructiveAction?
    public var errorMessage: String?

    @ObservationIgnored var logcatTask: Task<Void, Never>?
    @ObservationIgnored var telemetryTask: Task<Void, Never>?
    @ObservationIgnored var activeCommandTask: Task<Void, Never>?
    @ObservationIgnored var lastTelemetryDroppedFrames: UInt64 = 0

    public init(service: AdbDeveloperService) {
        self.service = service
    }

    public var filteredLogcatEntries: [LogcatEntry] {
        let pkgNeedle = logcatPackageFilter.trimmingCharacters(in: .whitespacesAndNewlines)
        let kwNeedle = logcatKeywordFilter.trimmingCharacters(in: .whitespacesAndNewlines)
        return logcatEntries.filter { entry in
            guard entry.level >= logcatMinLevel else { return false }
            if !pkgNeedle.isEmpty {
                let matchesPkg = entry.tag.localizedCaseInsensitiveContains(pkgNeedle)
                    || entry.message.localizedCaseInsensitiveContains(pkgNeedle)
                guard matchesPkg else { return false }
            }
            if !kwNeedle.isEmpty {
                let matchesKw = entry.message.localizedCaseInsensitiveContains(kwNeedle)
                    || entry.tag.localizedCaseInsensitiveContains(kwNeedle)
                    || String(entry.pid).contains(kwNeedle)
                guard matchesKw else { return false }
            }
            return true
        }
    }

    public var filteredPackages: [AdbPackageSummary] {
        let q = packageSearchQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return packages }
        return packages.filter { $0.packageName.localizedCaseInsensitiveContains(q) }
    }

    public func appendLogcatBatch(_ batch: [LogcatEntry]) {
        guard !batch.isEmpty, !isLogcatPaused else { return }
        logcatEntries.append(contentsOf: batch)
        if logcatEntries.count > Self.maxLogcatEntries {
            logcatEntries.removeFirst(logcatEntries.count - Self.maxLogcatEntries)
        }
    }

    public func recordShellResult(_ result: DevCommandResult) {
        shellHistory.insert(result, at: 0)
        if shellHistory.count > Self.maxShellHistory {
            shellHistory.removeLast(shellHistory.count - Self.maxShellHistory)
        }
    }

    public func terminateAllImmediately() {
        logcatTask?.cancel()
        logcatTask = nil
        telemetryTask?.cancel()
        telemetryTask = nil
        activeCommandTask?.cancel()
        activeCommandTask = nil
        isLogcatRunning = false
        isRunningShell = false
        service.terminateActiveLogcatImmediately()
    }
}
