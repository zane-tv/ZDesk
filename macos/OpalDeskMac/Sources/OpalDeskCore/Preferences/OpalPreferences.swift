import Foundation

/// UserDefaults-backed core preference flags shared across `OpalDeskCore` and `OpalDeskMac`.
public final class OpalPreferences: @unchecked Sendable {
    public static let developerModeEnabledKey = "opaldesk.pref.developerModeEnabled"

    private let defaults: UserDefaults
    private let lock = NSLock()

    public init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    /// Reveals Developer Mode tools (ADB Logcat, Shell, Port Reverse/Forward, UI Debug, Live Telemetry HUD).
    /// Always defaults to `false` (OFF) for clean consumer UX.
    public var developerModeEnabled: Bool {
        get {
            lock.withLock {
                defaults.object(forKey: Self.developerModeEnabledKey) as? Bool ?? false
            }
        }
        set {
            lock.withLock {
                defaults.set(newValue, forKey: Self.developerModeEnabledKey)
            }
        }
    }
}
