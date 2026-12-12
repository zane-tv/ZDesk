import Foundation
import Testing
@testable import OpalDeskCore

@Suite("OpalLocalizationTests", .serialized)
struct OpalLocalizationTests {
    @Test("Explicit preference overrides system languages")
    func testExplicitPreferenceOverridesSystemLanguages() {
        #expect(
            OpalL10n.resolveLanguage(preference: .en, preferredLanguages: ["zh-Hans-CN", "zh-CN"]) == .en
        )
        #expect(
            OpalL10n.resolveLanguage(preference: .vi, preferredLanguages: ["en-US", "zh-CN"]) == .vi
        )
        #expect(
            OpalL10n.resolveLanguage(preference: .zhHans, preferredLanguages: ["en-US", "fr-FR"]) == .zhHans
        )
    }

    @Test("System preference resolves Vietnamese variants to Vietnamese")
    func testSystemPreferenceResolvesVietnameseVariantsToVietnamese() {
        let vietnameseTags = ["vi", "vi-VN", "vi_VN", "VI-VN"]
        for tag in vietnameseTags {
            #expect(
                OpalL10n.resolveLanguage(preference: .system, preferredLanguages: [tag, "en-US"]) == .vi,
                "Expected '\(tag)' to resolve to .vi"
            )
        }
    }

    @Test("System preference resolves Chinese variants to Simplified Chinese")
    func testSystemPreferenceResolvesChineseVariantsToSimplifiedChinese() {
        let chineseTags = ["zh", "zh-CN", "zh-Hans", "zh-Hans-CN", "zh-SG", "zh-TW", "zh-HK", "zh_CN", "ZH-HANS"]
        for tag in chineseTags {
            #expect(
                OpalL10n.resolveLanguage(preference: .system, preferredLanguages: [tag, "en-US"]) == .zhHans,
                "Expected '\(tag)' to resolve to .zhHans"
            )
        }
    }

    @Test("System preference falls back to English for non-Chinese/Vietnamese locales")
    func testSystemPreferenceFallsBackToEnglishForNonChineseLocales() {
        let nonChineseLists: [[String]] = [
            ["en-US"],
            ["en-GB", "zh-Hans-CN"],
            ["ja-JP"],
            ["ko-KR"],
            ["fr-FR"],
            ["de-DE"],
            [],
            ["   "],
        ]
        for langs in nonChineseLists {
            #expect(
                OpalL10n.resolveLanguage(preference: .system, preferredLanguages: langs) == .en,
                "Expected \(langs) to fall back to .en"
            )
        }
    }

    @Test("Bundle loads English, Vietnamese, and Simplified Chinese copy")
    func testBundleLoadsEnglishAndSimplifiedChineseCopy() {
        #expect(OpalL10n.text("lang.system", language: .en) == "Follow System")
        #expect(OpalL10n.text("lang.system", language: .vi) == "Theo hệ thống")
        #expect(OpalL10n.text("lang.system", language: .zhHans) == "跟随系统")

        #expect(OpalL10n.text("lang.title", language: .en) == "Language")
        #expect(OpalL10n.text("lang.title", language: .vi) == "Ngôn ngữ")
        #expect(OpalL10n.text("lang.title", language: .zhHans) == "语言")

        #expect(OpalL10n.text("menu.quit_opaldesk", language: .en) == "Quit ZDesk")
        #expect(OpalL10n.text("menu.quit_opaldesk", language: .vi) == "Thoát ZDesk")
        #expect(OpalL10n.text("menu.quit_opaldesk", language: .zhHans) == "退出 ZDesk")

        #expect(OpalL10n.text("files.tab.files", language: .en) == "Phone Files")
        #expect(OpalL10n.text("files.tab.files", language: .zhHans) == "手机文件管理")

        #expect(OpalL10n.text("files.tab.storage", language: .en) == "Storage Analyzer")
        #expect(OpalL10n.text("files.tab.storage", language: .zhHans) == "存储空间分析")

        #expect(OpalL10n.text("call.status.ringing", language: .en) == "Incoming Call")
        #expect(OpalL10n.text("call.status.ringing", language: .zhHans) == "来电响铃")

        #expect(OpalL10n.pick(vi: "Sẵn sàng", zh: "就绪", en: "Ready", language: .vi) == "Sẵn sàng")
        #expect(OpalL10n.pick(vi: "Sẵn sàng", zh: "就绪", en: "Ready", language: .en) == "Ready")
        #expect(OpalL10n.pick(vi: "Sẵn sàng", zh: "就绪", en: "Ready", language: .zhHans) == "就绪")

        let prevPref = OpalL10n.currentPreference
        defer { OpalL10n.currentPreference = prevPref }
        OpalL10n.currentPreference = .vi
        #expect(AdbDeviceState.device.displayLabel == "Sẵn sàng")
        #expect(OpalCastDisplayMode.dex.displayName == "Bàn làm việc")
        #expect(DisplayResolutionPreset.matchWindow.title == "Tự khớp cửa sổ")
        OpalL10n.currentPreference = .en
        #expect(AdbDeviceState.device.displayLabel == "Ready")
        #expect(OpalCastDisplayMode.dex.displayName == "Desktop Workstation")
        #expect(DisplayResolutionPreset.matchWindow.title == "Match Window")
    }

    @Test("Formatted localization and missing key fallback")
    func testFormattedLocalizationAndMissingKeyFallback() {
        #expect(
            OpalL10n.format("hub.history.open_count_fmt", language: .en, 2, 3) == "Open 2/3"
        )
        #expect(
            OpalL10n.format("hub.history.open_count_fmt", language: .zhHans, 2, 3) == "已开 2/3"
        )
        #expect(
            OpalL10n.text("nonexistent.test.key", language: .en) == "nonexistent.test.key"
        )
        #expect(
            OpalL10n.text("nonexistent.test.key", language: .zhHans) == "nonexistent.test.key"
        )
    }

    @Test("English, Vietnamese, and Simplified Chinese strings have 100% key parity")
    func testEnglishAndSimplifiedChineseStringsHave100PercentKeyParity() throws {
        let enBundle = OpalL10n.localizationBundle(for: .en)
        let viBundle = OpalL10n.localizationBundle(for: .vi)
        let zhBundle = OpalL10n.localizationBundle(for: .zhHans)
        #expect(
            enBundle.bundleURL.standardizedFileURL != zhBundle.bundleURL.standardizedFileURL,
            "Simplified Chinese localization bundle must resolve distinctly from English bundle"
        )
        #expect(
            enBundle.bundleURL.standardizedFileURL != viBundle.bundleURL.standardizedFileURL,
            "Vietnamese localization bundle must resolve distinctly from English bundle"
        )

        let enURL = try #require(
            enBundle.url(forResource: "Localizable", withExtension: "strings"),
            "Missing Localizable.strings in en.lproj localization bundle"
        )
        let viURL = try #require(
            viBundle.url(forResource: "Localizable", withExtension: "strings"),
            "Missing Localizable.strings in vi.lproj localization bundle"
        )
        let zhURL = try #require(
            zhBundle.url(forResource: "Localizable", withExtension: "strings"),
            "Missing Localizable.strings in zh-Hans/zh-hans.lproj localization bundle"
        )

        let enDict = try #require(NSDictionary(contentsOf: enURL) as? [String: String])
        let viDict = try #require(NSDictionary(contentsOf: viURL) as? [String: String])
        let zhDict = try #require(NSDictionary(contentsOf: zhURL) as? [String: String])

        #expect(enDict.count > 300, "Expected comprehensive localization catalog")

        let enKeys = Set(enDict.keys)
        let viKeys = Set(viDict.keys)
        let zhKeys = Set(zhDict.keys)
        let missingInVi = enKeys.subtracting(viKeys).sorted()
        let extraInVi = viKeys.subtracting(enKeys).sorted()
        let missingInZh = enKeys.subtracting(zhKeys).sorted()
        let missingInEn = zhKeys.subtracting(enKeys).sorted()

        #expect(missingInVi.isEmpty, "Keys present in en.lproj but missing in vi.lproj: \(missingInVi)")
        #expect(extraInVi.isEmpty, "Keys present in vi.lproj but missing in en.lproj: \(extraInVi)")
        #expect(missingInZh.isEmpty, "Keys present in en.lproj but missing in zh-Hans.lproj: \(missingInZh)")
        #expect(missingInEn.isEmpty, "Keys present in zh-Hans.lproj but missing in en.lproj: \(missingInEn)")

        for (key, value) in enDict {
            #expect(!value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, "Empty en value for key '\(key)'")
        }
        for (key, value) in viDict {
            #expect(!value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, "Empty vi value for key '\(key)'")
        }
        for (key, value) in zhDict {
            #expect(!value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, "Empty zh-Hans value for key '\(key)'")
        }
    }
}
