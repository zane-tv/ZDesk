import Foundation

public enum AdbDeviceState: String, Sendable, Equatable {
    case device
    case unauthorized
    case offline
    case unknown

    public var displayLabel: String {
        switch self {
        case .device: return OpalL10n.text("adb.state.device")
        case .unauthorized: return OpalL10n.text("adb.state.unauthorized")
        case .offline: return OpalL10n.text("adb.state.offline")
        case .unknown: return OpalL10n.text("adb.state.unknown")
        }
    }
}

public struct AdbDevice: Sendable, Equatable, Identifiable, Hashable {
    public var id: String { serial }
    public let serial: String
    public let state: AdbDeviceState
    public let product: String
    public let model: String
    public let deviceCode: String
    public let transportId: String

    public init(
        serial: String,
        state: AdbDeviceState,
        product: String = "",
        model: String = "",
        deviceCode: String = "",
        transportId: String = ""
    ) {
        self.serial = serial
        self.state = state
        self.product = product
        self.model = model
        self.deviceCode = deviceCode
        self.transportId = transportId
    }

    public var displayName: String {
        if !model.isEmpty {
            return model.replacingOccurrences(of: "_", with: " ")
        }
        if !deviceCode.isEmpty {
            return deviceCode
        }
        return serial
    }

    public var isReady: Bool {
        state == .device
    }

    public var isWirelessAdb: Bool {
        serial.contains(":")
            || serial.contains("_adb-tls-connect")
            || serial.contains("_adb._tcp")
    }
}

public struct AdbForwardHandle: Sendable, Equatable {
    public let serial: String
    public let localPort: UInt16
    public let remoteAbstractSocket: String

    public init(
        serial: String,
        localPort: UInt16,
        remoteAbstractSocket: String = OpalCastProtocol.abstractSocketName
    ) {
        self.serial = serial
        self.localPort = localPort
        self.remoteAbstractSocket = remoteAbstractSocket
    }
}

public enum AdbError: Error, Sendable, Equatable, LocalizedError {
    case adbNotFound
    case commandTimedOut(command: String)
    case commandFailed(command: String, exitCode: Int32, stderr: String)
    case helperNotInstalled(serial: String)
    case untrustedApk(serial: String)
    case daemonStartFailed(detail: String)
    case forwardPortParseFailed(output: String)

    public var errorDescription: String? {
        switch self {
        case .adbNotFound:
            return OpalL10n.text("adb.err.not_found")
        case .commandTimedOut(let cmd):
            return OpalL10n.format("adb.err.timeout_fmt", cmd)
        case let .commandFailed(cmd, code, stderr):
            let detail = stderr.trimmingCharacters(in: .whitespacesAndNewlines)
            return OpalL10n.format("adb.err.cmd_failed_fmt", code, detail.isEmpty ? cmd : detail)
        case .helperNotInstalled(let serial):
            return OpalL10n.format("adb.err.helper_missing_fmt", serial)
        case .untrustedApk(let serial):
            return OpalL10n.format("adb.err.untrusted_apk_fmt", serial)
        case .daemonStartFailed(let detail):
            return OpalL10n.format("adb.err.daemon_start_fmt", detail)
        case .forwardPortParseFailed(let output):
            return OpalL10n.format("adb.err.forward_parse_fmt", output)
        }
    }
}
