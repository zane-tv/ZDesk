import Foundation
import os
import Testing
@testable import OpalDeskCore

@Suite("Developer Mode Core Engine, Parsers, Ring Buffer & Preferences")
struct DeveloperToolsTests {

    @Test("LogcatEntry parses threadtime lines across levels, tags with spaces, colons in message, and skips banners")
    func parseThreadtimeLogcatEntries() {
        #expect(LogcatEntry.parseThreadtime("--------- beginning of main") == nil)
        #expect(LogcatEntry.parseThreadtime("   ") == nil)
        #expect(LogcatEntry.parseThreadtime("not a valid logcat line") == nil)

        let standard = LogcatEntry.parseThreadtime(
            "04-12 18:45:10.123  1234  5678 D ActivityTaskManager: START u0 {act=android.intent.action.MAIN}",
            id: 42
        )
        #expect(standard != nil)
        #expect(standard?.id == 42)
        #expect(standard?.timestamp == "04-12 18:45:10.123")
        #expect(standard?.pid == 1234)
        #expect(standard?.tid == 5678)
        #expect(standard?.level == .debug)
        #expect(standard?.tag == "ActivityTaskManager")
        #expect(standard?.message == "START u0 {act=android.intent.action.MAIN}")

        let spacedTagAndColons = LogcatEntry.parseThreadtime(
            "12-31 23:59:59.999   900   901 E My Custom Tag  : Error: timeout: 5000ms"
        )
        #expect(spacedTagAndColons?.level == .error)
        #expect(spacedTagAndColons?.tag == "My Custom Tag")
        #expect(spacedTagAndColons?.message == "Error: timeout: 5000ms")

        let fatalAssert = LogcatEntry.parseThreadtime("01-01 00:00:00.001 10 11 A libc: Fatal signal 11")
        #expect(fatalAssert?.level == .fatal)

        // Priority ordering
        #expect(LogcatLevel.verbose < LogcatLevel.debug)
        #expect(LogcatLevel.debug < LogcatLevel.info)
        #expect(LogcatLevel.info < LogcatLevel.warn)
        #expect(LogcatLevel.warn < LogcatLevel.error)
        #expect(LogcatLevel.error < LogcatLevel.fatal)
    }

    @Test("AdbPortRule parses reverse --list and forward --list outputs including mDNS serials with spaces")
    func parseAdbPortRules() {
        let reverseOutput = """
        UsbFfs tcp:8081 tcp:8081
        (reverse) tcp:5173 tcp:5173
        host-12 tcp:3000 tcp:3000
        UsbFfs tcp:8081 tcp:8081
        """
        let reverseRules = AdbPortRule.parsePortRules(reverseOutput, direction: .reverse, defaultSerial: "SER123")
        #expect(reverseRules.count == 3)
        #expect(reverseRules[0] == AdbPortRule(direction: .reverse, serial: "SER123", sourceSpec: "tcp:8081", targetSpec: "tcp:8081"))
        #expect(reverseRules[1] == AdbPortRule(direction: .reverse, serial: "SER123", sourceSpec: "tcp:5173", targetSpec: "tcp:5173"))
        #expect(reverseRules[2] == AdbPortRule(direction: .reverse, serial: "SER123", sourceSpec: "tcp:3000", targetSpec: "tcp:3000"))

        let forwardOutput = """
        4a8c1234 tcp:19988 localabstract:opaldesk
        adb-7145c462-cZWI2H (3)._adb-tls-connect._tcp tcp:8080 tcp:8080
        adb-7145c462-cZWI2H (3)._adb-tls-connect._tcp tcp:9100 tcp:9100
        """
        let allForwards = AdbPortRule.parsePortRules(forwardOutput, direction: .forward)
        #expect(allForwards.count == 3)
        #expect(allForwards[0].serial == "4a8c1234")
        #expect(allForwards[0].sourceSpec == "tcp:19988")
        #expect(allForwards[0].targetSpec == "localabstract:opaldesk")
        #expect(allForwards[1].serial == "adb-7145c462-cZWI2H (3)._adb-tls-connect._tcp")
        #expect(allForwards[1].sourceSpec == "tcp:8080")

        let filtered = AdbPortRule.parsePortRules(
            forwardOutput,
            direction: .forward,
            defaultSerial: "adb-7145c462-cZWI2H (3)._adb-tls-connect._tcp",
            filterSerial: "adb-7145c462-cZWI2H (3)._adb-tls-connect._tcp"
        )
        #expect(filtered.count == 2)
        #expect(filtered.map(\.sourceSpec) == ["tcp:8080", "tcp:9100"])

        #expect(AdbPortPreset.reversePresets.map(\.remotePort) == [8081, 5173, 3000, 8080, 9100])
    }

    @Test("ForegroundActivityInfo extracts topResumedActivity, mResumedActivity, and mCurrentFocus")
    func parseForegroundActivityOutputs() {
        let android14Dump = """
          mFocusedApp=ActivityRecord{abc u0 com.android.launcher/.Launcher t1}
          topResumedActivity=ActivityRecord{9988aa u0 io.github.lengsukq.opaldesk/.MainActivity t42}
        """
        let fg1 = ForegroundActivityInfo.parseForegroundActivity(from: android14Dump)
        #expect(fg1?.packageName == "io.github.lengsukq.opaldesk")
        #expect(fg1?.activityName == ".MainActivity")
        #expect(fg1?.componentName == "io.github.lengsukq.opaldesk/.MainActivity")

        let windowDump = """
          mCurrentFocus=Window{deadbeef u0 com.example.shop/com.example.shop.CheckoutActivity}
        """
        let fg2 = ForegroundActivityInfo.parseForegroundActivity(from: windowDump)
        #expect(fg2?.packageName == "com.example.shop")
        #expect(fg2?.activityName == "com.example.shop.CheckoutActivity")

        #expect(ForegroundActivityInfo.parseForegroundActivity(from: "mCurrentFocus=null\n") == nil)
    }

    @Test("AndroidUiDebugState parses batched shell probe output accurately")
    func parseAndroidUiDebugState() {
        let probeOutput = """
        LAYOUT_BOUNDS=true
        SHOW_TOUCHES=1
        POINTER_LOC=0
        ANIM_SCALE=0.5
        NIGHT_MODE=Night mode: yes
        STAY_ON=3
        DEMO_MODE=1
        Physical size: 1080x2400
        Override size: 720x1600
        Physical density: 440
        Override density: 320
        """
        let state = AndroidUiDebugState.parse(from: probeOutput)
        #expect(state.layoutBounds == true)
        #expect(state.showTaps == true)
        #expect(state.pointerLocation == false)
        #expect(state.animationScale == 0.5)
        #expect(state.darkMode == true)
        #expect(state.stayAwake == true)
        #expect(state.demoStatusBar == true)
        #expect(state.physicalSize == "1080x2400")
        #expect(state.overrideSize == "720x1600")
        #expect(state.physicalDensity == 440)
        #expect(state.overrideDensity == 320)

        let defaultsOutput = """
        LAYOUT_BOUNDS=false
        SHOW_TOUCHES=null
        POINTER_LOC=0
        ANIM_SCALE=null
        NIGHT_MODE=Night mode: no
        STAY_ON=0
        DEMO_MODE=0
        Physical size: 1440x3120
        Physical density: 560
        """
        let cleanState = AndroidUiDebugState.parse(from: defaultsOutput)
        #expect(cleanState.layoutBounds == false)
        #expect(cleanState.showTaps == false)
        #expect(cleanState.animationScale == 1.0)
        #expect(cleanState.darkMode == false)
        #expect(cleanState.stayAwake == false)
        #expect(cleanState.demoStatusBar == false)
        #expect(cleanState.overrideSize == nil)
        #expect(cleanState.overrideDensity == nil)
    }

    @Test("AdbPackageSummary parses pm list packages output and validates package names safely")
    func parsePackagesAndValidateNames() {
        let pmOutput = """
        package:com.zeta.app
        package:/data/app/base.apk=com.alpha.tool
        package:com.zeta.app
        """
        let list = AdbPackageSummary.parsePackageList(pmOutput, isThirdParty: true)
        #expect(list.count == 2)
        #expect(list[0].packageName == "com.alpha.tool")
        #expect(list[0].apkPath == "/data/app/base.apk")
        #expect(list[1].packageName == "com.zeta.app")
        #expect(list[1].apkPath == nil)

        #expect(AdbPackageSummary.isValidPackageName("io.github.lengsukq.opaldesk") == true)
        #expect(AdbPackageSummary.isValidPackageName("com.example.app; rm -rf /") == false)
        #expect(AdbPackageSummary.isValidPackageName("") == false)
        #expect(AdbPackageSummary.isValidPackageName("nodotpackage") == false)
    }

    @Test("StreamTelemetryHistory enforces 60-sample ring buffer capacity and computes summary stats")
    func telemetryRingBufferEvictionAndStats() {
        var history = StreamTelemetryHistory(capacity: 60)
        #expect(history.capacity == 60)
        #expect(history.isEmpty)

        for i in 1...75 {
            history.append(StreamTelemetrySample(
                fps: Double(i),
                bitrateMbps: Double(i) * 0.5,
                rttMs: Double(i * 2),
                droppedFrames: UInt64(i),
                droppedFramesDelta: 1,
                audioBufferedPackets: i % 8,
                audioPrebuffering: i == 75,
                audioUnderruns: UInt64(i / 10),
                videoWidth: 1920,
                videoHeight: 1080,
                codecName: "HEVC"
            ))
        }

        // Oldest 15 samples evicted; samples 16..75 remain.
        #expect(history.count == 60)
        #expect(history.samples.first?.fps == 16.0)
        #expect(history.latest?.fps == 75.0)
        #expect(history.peakRttMs == 150.0)
        #expect(history.totalDroppedFrames == 75)
        #expect(history.totalAudioUnderruns == 7)
        #expect(abs(history.averageFPS - 45.5) < 0.001)

        let table = history.exportTelemetryTable()
        #expect(table.contains("samples=60/60"))
        #expect(table.contains("1920x1080,HEVC"))

        history.clear()
        #expect(history.isEmpty)
    }

    @Test("OpalPreferences.developerModeEnabled defaults to false and persists across instances")
    func developerModePreferenceDefaultAndPersistence() throws {
        let suiteName = "io.github.lengsukq.opaldesk.tests.devprefs.\(UUID().uuidString)"
        let defaults = try #require(UserDefaults(suiteName: suiteName))
        defaults.removePersistentDomain(forName: suiteName)
        defer { defaults.removePersistentDomain(forName: suiteName) }

        let prefs1 = OpalPreferences(defaults: defaults)
        #expect(prefs1.developerModeEnabled == false)

        prefs1.developerModeEnabled = true
        #expect(prefs1.developerModeEnabled == true)

        let prefs2 = OpalPreferences(defaults: defaults)
        #expect(prefs2.developerModeEnabled == true)

        prefs2.developerModeEnabled = false
        let prefs3 = OpalPreferences(defaults: defaults)
        #expect(prefs3.developerModeEnabled == false)
    }

    @Test("AudioStreamPlayer telemetrySnapshot exposes lock-only audio metrics without blocking")
    func audioTelemetrySnapshotDefaultsAndMute() {
        let player = AudioStreamPlayer()
        defer { player.stop() }

        let initial = player.telemetrySnapshot()
        #expect(initial.isConfigured == false)
        #expect(initial.isMuted == false)
        #expect(initial.isPrebuffering == true)
        #expect(initial.bufferedPackets == 0)
        #expect(initial.underrunCount == 0)
        #expect(initial.prebufferTargetPackets == AudioStreamPlayer.prebufferPackets)

        player.setMuted(true)
        #expect(player.telemetrySnapshot().isMuted == true)
    }

    @Test("AdbDeveloperService builds safe ADB commands and rejects invalid inputs")
    func adbDeveloperServiceCommandConstructionAndGuards() async throws {
        let tempDir = FileManager.default.temporaryDirectory
            .appendingPathComponent("opaldesk-devsvc-test-\(UUID().uuidString)", isDirectory: true)
        try FileManager.default.createDirectory(at: tempDir, withIntermediateDirectories: true)
        defer { try? FileManager.default.removeItem(at: tempDir) }

        let fakeAdb = tempDir.appendingPathComponent("adb")
        try "#!/bin/sh\nexit 0\n".write(to: fakeAdb, atomically: true, encoding: .utf8)
        try FileManager.default.setAttributes([.posixPermissions: 0o755], ofItemAtPath: fakeAdb.path)

        let recordedArgs = OSAllocatedUnfairLock<[[String]]>(initialState: [])
        let adbMgr = AdbManager(customAdbPath: fakeAdb.path, journalURL: tempDir.appendingPathComponent("j.json"))
        let service = AdbDeveloperService(adbManager: adbMgr) { _, args, _ in
            recordedArgs.withLock { $0.append(args) }
            return (0, "Starting: Intent { act=android.intent.action.VIEW }\n", "")
        }

        // Deep link safely single-quotes query parameters & single quotes
        let dlRes = try await service.openDeepLink(serial: "DEV1", uri: "myapp://open?a=1&b=it's")
        #expect(dlRes.succeeded)
        let lastArgs = recordedArgs.withLock { $0.last }
        #expect(lastArgs == ["-s", "DEV1", "shell", "am start -a android.intent.action.VIEW -d 'myapp://open?a=1&b=it'\\''s'"])

        // Invalid package name rejected before invoking ADB
        await #expect(throws: AdbDeveloperError.invalidPackageName("bad;id")) {
            _ = try await service.clearAppData(serial: "DEV1", packageName: "bad;id")
        }

        // Layout bounds uses debug.layout + SYSPROPS_TRANSACTION
        try await service.setLayoutBounds(serial: "DEV1", enabled: true)
        let boundsArgs = recordedArgs.withLock { $0.last }
        #expect(boundsArgs == ["-s", "DEV1", "shell", "setprop debug.layout true && service call activity 1599295570 >/dev/null 2>&1"])

        // Animation scale writes all three global scales
        try await service.setAnimationScale(serial: "DEV1", scale: 0.5)
        let animCmd = recordedArgs.withLock { $0.last?.last ?? "" }
        #expect(animCmd.contains("window_animation_scale 0.5"))
        #expect(animCmd.contains("transition_animation_scale 0.5"))
        #expect(animCmd.contains("animator_duration_scale 0.5"))
    }
}
