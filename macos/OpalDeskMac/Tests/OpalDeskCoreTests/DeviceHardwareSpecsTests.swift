import Foundation
import Testing
@testable import OpalDeskCore

@Suite("DeviceHardwareSpecs & DEVICE_STATE Telemetry Decoding")
struct DeviceHardwareSpecsTests {

    @Test("DeviceStatePayload decodes full nested specs telemetry and computes RAM/storage usage")
    func decodeDeviceStateWithFullSpecs() throws {
        let json = """
        {
          "deviceName": "OPPO Find X5 Pro",
          "width": 1920,
          "height": 1080,
          "dpi": 240,
          "fps": 120.0,
          "batteryPct": 82,
          "specs": {
            "manufacturer": "OPPO",
            "model": "PFEM10",
            "brand": "OPPO",
            "soc": "SM8450",
            "hardware": "qcom",
            "abi": "arm64-v8a",
            "cpuCores": 8,
            "androidRelease": "16",
            "androidSdk": 36,
            "ramTotalMb": 12288,
            "ramAvailMb": 4820,
            "storageTotalMb": 245760,
            "storageAvailMb": 132400,
            "screenWidth": 1440,
            "screenHeight": 3216,
            "screenRefreshHz": 120,
            "batteryTempC": 34.2,
            "batteryCharging": true
          }
        }
        """

        let state = try DeviceStatePayload.decode(from: Data(json.utf8))
        #expect(state.deviceName == "OPPO Find X5 Pro")
        #expect(state.batteryPct == 82)

        let specs = try #require(state.specs)
        #expect(specs.hasAnySpecs == true)
        #expect(specs.manufacturer == "OPPO")
        #expect(specs.model == "PFEM10")
        #expect(specs.brand == "OPPO")
        #expect(specs.soc == "SM8450")
        #expect(specs.hardware == "qcom")
        #expect(specs.abi == "arm64-v8a")
        #expect(specs.cpuCores == 8)
        #expect(specs.androidRelease == "16")
        #expect(specs.androidSdk == 36)
        #expect(specs.ramTotalMb == 12_288)
        #expect(specs.ramAvailMb == 4_820)
        #expect(specs.ramUsedMb == 7_468)
        #expect(abs(specs.ramUsedFraction - (7_468.0 / 12_288.0)) < 0.0001)
        #expect(specs.storageTotalMb == 245_760)
        #expect(specs.storageAvailMb == 132_400)
        #expect(specs.storageUsedMb == 113_360)
        #expect(abs(specs.storageUsedFraction - (113_360.0 / 245_760.0)) < 0.0001)
        #expect(specs.screenWidth == 1440)
        #expect(specs.screenHeight == 3216)
        #expect(specs.screenRefreshHz == 120)
        #expect(specs.batteryTempC == 34.2)
        #expect(specs.validBatteryTempC == 34.2)
        #expect(specs.batteryCharging == true)
        #expect(specs.displayModelName == "OPPO PFEM10")
        #expect(specs.displayProcessorName == "SM8450")
    }

    @Test("DeviceStatePayload decodes legacy payloads without specs cleanly (backward compatibility)")
    func decodeLegacyDeviceStateWithoutSpecs() throws {
        let json = """
        {
          "deviceName": "LG V50 ThinQ",
          "width": 1920,
          "height": 1080,
          "dpi": 240,
          "fps": 60.0,
          "batteryPct": 65
        }
        """

        let state = try DeviceStatePayload.decode(from: Data(json.utf8))
        #expect(state.deviceName == "LG V50 ThinQ")
        #expect(state.batteryPct == 65)
        #expect(state.specs == nil)
    }

    @Test("DeviceHardwareSpecs handles partial JSON, brand prefix deduplication, and invalid bounds safely")
    func decodePartialSpecsAndClamping() throws {
        let json = """
        {
          "deviceName": "Pixel 9",
          "specs": {
            "brand": "Google",
            "model": "Google Pixel 9",
            "hardware": "tensor",
            "ramTotalMb": 8192,
            "ramAvailMb": 9999,
            "storageTotalMb": 0,
            "storageAvailMb": 500,
            "batteryTempC": -1.0
          }
        }
        """

        let state = try DeviceStatePayload.decode(from: Data(json.utf8))
        let specs = try #require(state.specs)
        #expect(specs.hasAnySpecs == true)
        #expect(specs.displayModelName == "Google Pixel 9")
        #expect(specs.displayProcessorName == "tensor")
        #expect(specs.ramUsedMb == 0)
        #expect(specs.ramUsedFraction == 0)
        #expect(specs.storageUsedMb == 0)
        #expect(specs.storageUsedFraction == 0)
        #expect(specs.validBatteryTempC == nil)
        #expect(specs.cpuCores == 0)
        #expect(specs.batteryCharging == false)

        let emptySpecs = DeviceHardwareSpecs()
        #expect(emptySpecs.hasAnySpecs == false)
    }
}
