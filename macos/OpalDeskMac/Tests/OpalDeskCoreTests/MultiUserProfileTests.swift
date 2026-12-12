import Foundation
import OpalDeskCore
import Testing

@Suite("MultiUserProfileTests")
struct MultiUserProfileTests {
    @Test("RemoteAppInfo decodes multi-user fields and preserves unique IDs")
    func testRemoteAppInfoDecodesMultiUserFieldsAndPreservesUniqueIds() throws {
        let json = """
        {
          "apps": [
            {"pkg": "com.tencent.mm", "cls": ".ui.LauncherUI", "label": "WeChat", "runningOnExt": true, "taskId": 10},
            {"pkg": "com.tencent.mm", "cls": ".ui.LauncherUI", "label": "WeChat", "runningOnExt": false, "taskId": -1, "userId": 999, "profileType": "clone"},
            {"pkg": "com.slack.app", "label": "Slack", "userId": 10, "profileType": "work"}
          ]
        }
        """
        let payload = try AppListPayload.decode(from: Data(json.utf8))
        #expect(payload.apps.count == 3)

        let primary = payload.apps[0]
        #expect(primary.userId == 0)
        #expect(primary.profileType == "")
        #expect(!primary.isSecondaryProfile)
        #expect(primary.appKey == "com.tencent.mm")
        #expect(primary.profileBadgeText == nil)

        let clone = payload.apps[1]
        #expect(clone.userId == 999)
        #expect(clone.profileType == "clone")
        #expect(clone.isSecondaryProfile)
        #expect(clone.appKey == "com.tencent.mm#u999")
        #expect(primary.id != clone.id)
        #expect(clone.profileBadgeText != nil)

        let work = payload.apps[2]
        #expect(work.userId == 10)
        #expect(work.profileType == "work")
        #expect(work.appKey == "com.slack.app#u10")

        let parsedPrimary = RemoteAppInfo.parseAppKey("com.tencent.mm")
        #expect(parsedPrimary.pkg == "com.tencent.mm")
        #expect(parsedPrimary.userId == 0)

        let parsedClone = RemoteAppInfo.parseAppKey("com.tencent.mm#u999")
        #expect(parsedClone.pkg == "com.tencent.mm")
        #expect(parsedClone.userId == 999)
    }

    @Test("Hello and WindowAction payloads encode userId conditionally")
    func testHelloAndWindowActionPayloadsEncodeUserIdConditionally() throws {
        let primaryHello = try HelloPayload(
            clientName: "Mac",
            clientId: "cid",
            sessionRole: OpalCastSessionRole.standaloneApp.rawValue,
            appPackage: "com.tencent.mm"
        ).encode()
        let primaryObj = try #require(JSONSerialization.jsonObject(with: primaryHello) as? [String: Any])
        #expect(primaryObj["appUserId"] == nil)

        let cloneHello = try HelloPayload(
            clientName: "Mac",
            clientId: "cid",
            sessionRole: OpalCastSessionRole.standaloneApp.rawValue,
            appPackage: "com.tencent.mm",
            appUserId: 999
        ).encode()
        let cloneObj = try #require(JSONSerialization.jsonObject(with: cloneHello) as? [String: Any])
        #expect(cloneObj["appUserId"] as? Int == 999)

        let launchPrimary = try WindowActionPayload.launchApp(pkg: "com.tencent.mm").encode()
        let launchPrimaryObj = try #require(JSONSerialization.jsonObject(with: launchPrimary) as? [String: Any])
        #expect(launchPrimaryObj["userId"] == nil)

        let launchClone = try WindowActionPayload.launchApp(pkg: "com.tencent.mm", userId: 999).encode()
        let launchCloneObj = try #require(JSONSerialization.jsonObject(with: launchClone) as? [String: Any])
        #expect(launchCloneObj["userId"] as? Int == 999)
    }

    @Test("Popout history and preferences isolate primary and cloned apps")
    func testPopoutHistoryAndPreferencesIsolatePrimaryAndClonedApp() throws {
        let primary = PopoutHistoryEntry(
            appPackage: "com.tencent.mm",
            appLabel: "WeChat",
            deviceKey: "adb:dev1",
            deviceName: "Xiaomi",
            transportKind: "usb",
            lastOpenedAtMs: 1000
        )
        let clone = PopoutHistoryEntry(
            appPackage: "com.tencent.mm",
            appLabel: "WeChat",
            deviceKey: "adb:dev1",
            deviceName: "Xiaomi",
            transportKind: "usb",
            lastOpenedAtMs: 2000,
            appUserId: 999,
            appProfileType: "clone"
        )
        #expect(primary.id != clone.id)
        #expect(primary.id == "adb:dev1::com.tencent.mm")
        #expect(clone.id == "adb:dev1::com.tencent.mm#u999")

        var list = PopoutHistoryLogic.recordLaunch(existing: [], incoming: primary)
        list = PopoutHistoryLogic.recordLaunch(existing: list, incoming: clone)
        #expect(list.count == 2)

        list = PopoutHistoryLogic.updatePinPreference(
            existing: list,
            appPackage: "com.tencent.mm",
            deviceKey: "adb:dev1",
            pinnedOnTop: true,
            appUserId: 999
        )
        #expect(!(list.first(where: { $0.appUserId == 0 })?.pinnedOnTop ?? true))
        #expect(list.first(where: { $0.appUserId == 999 })?.pinnedOnTop == true)
    }

    @Test("Deep link and shortcut builder support userId round-trip")
    func testDeepLinkAndShortcutBuilderSupportUserIdRoundTrip() throws {
        let url = try OpalDeskDeepLink.buildPopoutURL(
            packageName: "com.tencent.mm",
            label: "WeChat",
            deviceKey: "adb:dev1",
            userId: 999
        )
        #expect(url.absoluteString.contains("userId=999"))
        guard case let .popout(parsed) = try OpalDeskDeepLink.parse(url) else {
            Issue.record("Expected popout route")
            return
        }
        #expect(parsed.packageName == "com.tencent.mm")
        #expect(parsed.userId == 999)

        let id0 = AppShortcutBuilder.makeBundleIdentifier(packageName: "com.tencent.mm", deviceKey: "adb:dev1", userId: 0)
        let id999 = AppShortcutBuilder.makeBundleIdentifier(packageName: "com.tencent.mm", deviceKey: "adb:dev1", userId: 999)
        #expect(id0 != id999)

        let tmpDir = FileManager.default.temporaryDirectory.appendingPathComponent("opaldesk-multiuser-test-\(UUID().uuidString)", isDirectory: true)
        defer { try? FileManager.default.removeItem(at: tmpDir) }

        let primaryShortcut = try AppShortcutBuilder.createShortcut(
            spec: AppShortcutSpec(packageName: "com.tencent.mm", appLabel: "WeChat", deviceKey: "adb:dev1", userId: 0),
            in: tmpDir
        )
        let cloneShortcut = try AppShortcutBuilder.createShortcut(
            spec: AppShortcutSpec(packageName: "com.tencent.mm", appLabel: "WeChat", deviceKey: "adb:dev1", userId: 999, profileType: "clone"),
            in: tmpDir
        )
        #expect(primaryShortcut.bundleURL != cloneShortcut.bundleURL)
        let listed = try AppShortcutBuilder.listShortcuts(in: tmpDir)
        #expect(listed.count == 2)
        #expect(listed.contains { $0.appKey == "com.tencent.mm" && $0.userId == 0 })
        #expect(listed.contains { $0.appKey == "com.tencent.mm#u999" && $0.userId == 999 })
    }
}
