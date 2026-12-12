package io.github.lengsukq.opaldesk

import io.github.lengsukq.opaldesk.guide.OpalGuidePolicy
import io.github.lengsukq.opaldesk.update.AppUpdateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale

class OpalGuidePolicyTest {

    @Test
    fun bundledDefaultGuidesAreValidAcrossAllLocalesAndUseAllowedZDeskUrls() {
        val vi = OpalGuidePolicy.defaultGuideForLocale(Locale.forLanguageTag("vi"))
        val en = OpalGuidePolicy.defaultGuideForLocale(Locale.US)
        val zh = OpalGuidePolicy.defaultGuideForLocale(Locale.SIMPLIFIED_CHINESE)

        assertEquals(OpalGuidePolicy.DEFAULT_GUIDE_VI, OpalGuidePolicy.DEFAULT_GUIDE)
        assertEquals(OpalGuidePolicy.DEFAULT_GUIDE_VI, vi)
        assertEquals(OpalGuidePolicy.DEFAULT_GUIDE_EN, en)
        assertEquals(OpalGuidePolicy.DEFAULT_GUIDE_ZH, zh)
        assertEquals(OpalGuidePolicy.DEFAULT_GUIDE_EN, OpalGuidePolicy.defaultGuideForLocale(Locale.JAPAN))

        for (doc in listOf(vi, en, zh)) {
            assertTrue(doc.headline.isNotBlank())
            assertTrue(doc.headline.contains("ZDesk"))
            assertTrue(doc.sections.size >= 2)
            assertTrue(doc.sections.all { it.items.isNotEmpty() })
            assertEquals(3, doc.links.size)
            for (link in doc.links) {
                assertFalse("No QQ links expected", link.action == OpalGuidePolicy.ACTION_JOIN_QQ)
                if (link.action == OpalGuidePolicy.ACTION_OPEN_URL) {
                    assertTrue(
                        "Default guide link must be allowlisted: ${link.url}",
                        OpalGuidePolicy.isAllowedExternalLinkUrl(link.url),
                    )
                    assertTrue(
                        "Default guide link must point to zane-tv/ZDesk: ${link.url}",
                        link.url.contains("zane-tv/ZDesk") || link.url.contains("zane-tv.github.io/ZDesk"),
                    )
                }
            }
            for (item in doc.sections.flatMap { it.items }) {
                assertFalse("No QQ group ID expected in built-in guide", item.body.contains("1042317917"))
                if (item.action == OpalGuidePolicy.ACTION_OPEN_URL) {
                    assertTrue(
                        "Item open_url must be allowlisted: ${item.url}",
                        OpalGuidePolicy.isAllowedExternalLinkUrl(item.url),
                    )
                }
            }
        }
    }

    @Test
    fun repositorySiteGuideJsonParsesCleanlyAcrossAllThreeLocales() {
        val candidates = listOf(
            File("../site/guide.json"),
            File("site/guide.json"),
        )
        val guideFile = candidates.firstOrNull { it.isFile }
        assertNotNull("Expected site/guide.json in repository", guideFile)
        val raw = guideFile!!.readText(StandardCharsets.UTF_8)
        assertFalse("site/guide.json must not reference upstream lengsukq", raw.contains("lengsukq"))
        assertFalse("site/guide.json must not reference QQ group", raw.contains("1042317917"))

        val vi = OpalGuidePolicy.parseGuideJson(raw, Locale.forLanguageTag("vi-VN"))
        val en = OpalGuidePolicy.parseGuideJson(raw, Locale.US)
        val zh = OpalGuidePolicy.parseGuideJson(raw, Locale.SIMPLIFIED_CHINESE)

        assertNotNull("site/guide.json must parse cleanly for vi", vi)
        assertNotNull("site/guide.json must parse cleanly for en", en)
        assertNotNull("site/guide.json must parse cleanly for zh", zh)

        assertEquals("Hướng dẫn sử dụng ZDesk", vi!!.headline)
        assertEquals("ZDesk User Guide", en!!.headline)
        assertEquals("ZDesk 使用指南", zh!!.headline)

        for (parsed in listOf(vi, en, zh)) {
            assertEquals(2, parsed.schemaVersion)
            assertTrue(parsed.updatedAt.isNotBlank())
            assertNotNull(parsed.announcement)
            assertEquals(2, parsed.sections.size)
            assertEquals("features", parsed.sections[0].id)
            assertEquals("tips", parsed.sections[1].id)
            assertTrue(parsed.sections[0].items.size >= 4)
            assertTrue(parsed.sections[1].items.size >= 3)
            assertEquals(3, parsed.links.size)
            assertTrue(parsed.links.all { it.url.startsWith("https://github.com/zane-tv/ZDesk") })
        }
    }

    @Test
    fun parseGuideJsonStripsDisallowedLinksAndInvalidItems() {
        val json = """
            {
              "schemaVersion": 1,
              "updatedAt": "2026-12-12",
              "headline": "自定义热更新标题",
              "subtitle": "云端副标题",
              "announcement": {
                "badge": "热更通知",
                "title": "新功能上线",
                "body": "支持实时更新指南内容。"
              },
              "sections": [
                {
                  "id": "sec1",
                  "title": "特性",
                  "items": [
                    {
                      "badge": "NEW",
                      "accent": "EMERALD",
                      "title": "有效卡片",
                      "body": "有效正文",
                      "action": "open_shortcuts",
                      "actionLabel": "快捷键"
                    },
                    {
                      "title": "Untrusted item URL",
                      "body": "Action should be stripped when URL is untrusted",
                      "action": "open_url",
                      "actionLabel": "Bad",
                      "url": "https://evil.example/phish"
                    },
                    {
                      "title": "",
                      "body": "无标题项应跳过"
                    }
                  ]
                },
                {
                  "id": "empty_sec",
                  "title": "空分组",
                  "items": []
                }
              ],
              "links": [
                { "label": "GitHub", "url": "https://github.com/zane-tv/ZDesk", "action": "open_url" },
                { "label": "官网", "url": "https://zane-tv.github.io/ZDesk/", "action": "open_url" },
                { "label": "旧上游", "url": "https://lengsukq.github.io/OpalDesk/", "action": "open_url" },
                { "label": "恶意HTTP", "url": "http://github.com/zane-tv/ZDesk", "action": "open_url" },
                { "label": "恶意域名", "url": "https://github.com.evil.example/phish", "action": "open_url" }
              ]
            }
        """.trimIndent()

        val doc = OpalGuidePolicy.parseGuideJson(json, Locale.SIMPLIFIED_CHINESE)
        assertNotNull(doc)
        assertEquals("2026-12-12", doc!!.updatedAt)
        assertEquals("自定义热更新标题", doc.headline)
        assertEquals("热更通知", doc.announcement?.badge)
        assertEquals(1, doc.sections.size)
        assertEquals(2, doc.sections[0].items.size)
        assertEquals("emerald", doc.sections[0].items[0].accent)
        assertEquals("", doc.sections[0].items[1].action)
        assertEquals("", doc.sections[0].items[1].url)
        assertEquals(2, doc.links.size)
        assertEquals(listOf("GitHub", "官网"), doc.links.map { it.label })
    }

    @Test
    fun parseGuideJsonRejectsMalformedEmptyOrOversizedPayload() {
        assertNull(OpalGuidePolicy.parseGuideJson(""))
        assertNull(OpalGuidePolicy.parseGuideJson("   "))
        assertNull(OpalGuidePolicy.parseGuideJson("not-json"))
        assertNull(OpalGuidePolicy.parseGuideJson("""{"headline":"no sections"}"""))
        assertNull(OpalGuidePolicy.parseGuideJson("""{"sections":[]}"""))
        val oversized = "{\"sections\":[{\"title\":\"x\",\"items\":[{\"title\":\"a\",\"body\":\"" +
            "x".repeat(130_000) + "\"}]}]}"
        assertNull(OpalGuidePolicy.parseGuideJson(oversized))
    }

    @Test
    fun buildFetchUrlsRespectsPreferredDownloadRouteAndAllowlist() {
        val p1 = OpalGuidePolicy.buildFetchUrls(AppUpdateLogic.DownloadRoute.PROXY_1)
        assertTrue(p1.first().startsWith("https://gh-proxy.com/"))
        assertEquals(4, p1.size)
        assertTrue(p1.all { OpalGuidePolicy.isAllowedFetchUrl(it) })
        assertTrue(p1.all { it.contains("zane-tv") })

        val p2 = OpalGuidePolicy.buildFetchUrls(AppUpdateLogic.DownloadRoute.PROXY_2)
        assertTrue(p2.first().startsWith("https://ghfast.top/"))
        assertEquals(4, p2.size)
        assertTrue(p2.all { OpalGuidePolicy.isAllowedFetchUrl(it) })

        val direct = OpalGuidePolicy.buildFetchUrls(AppUpdateLogic.DownloadRoute.DIRECT)
        assertEquals(OpalGuidePolicy.GITHUB_PAGES_GUIDE_URL, direct.first())
        assertEquals(OpalGuidePolicy.RAW_GITHUB_GUIDE_URL, direct[1])
        assertEquals(4, direct.size)
        assertTrue(direct.all { OpalGuidePolicy.isAllowedFetchUrl(it) })
    }

    @Test
    fun allowlistsRejectHttpUpstreamAndSpoofedHosts() {
        assertTrue(OpalGuidePolicy.isAllowedFetchUrl(OpalGuidePolicy.GITHUB_PAGES_GUIDE_URL))
        assertTrue(OpalGuidePolicy.isAllowedFetchUrl(OpalGuidePolicy.RAW_GITHUB_GUIDE_URL))
        assertFalse(OpalGuidePolicy.isAllowedFetchUrl("https://lengsukq.github.io/OpalDesk/guide.json"))
        assertFalse(OpalGuidePolicy.isAllowedFetchUrl("http://zane-tv.github.io/ZDesk/guide.json"))
        assertFalse(OpalGuidePolicy.isAllowedFetchUrl("https://zane-tv.github.io.evil.com/guide.json"))
        assertFalse(OpalGuidePolicy.isAllowedFetchUrl("https://evil.com@zane-tv.github.io/ZDesk/guide.json"))
        assertFalse(OpalGuidePolicy.isAllowedFetchUrl("javascript:alert(1)"))

        assertTrue(OpalGuidePolicy.isAllowedExternalLinkUrl(OpalGuidePolicy.GITHUB_REPO_URL))
        assertTrue(OpalGuidePolicy.isAllowedExternalLinkUrl(OpalGuidePolicy.GITHUB_RELEASES_URL))
        assertTrue(OpalGuidePolicy.isAllowedExternalLinkUrl(OpalGuidePolicy.GITHUB_ISSUES_URL))
        assertTrue(OpalGuidePolicy.isAllowedExternalLinkUrl(OpalGuidePolicy.GITHUB_PAGES_HOME_URL))
        assertFalse(OpalGuidePolicy.isAllowedExternalLinkUrl("https://lengsukq.github.io/OpalDesk/"))
        assertFalse(OpalGuidePolicy.isAllowedExternalLinkUrl("http://github.com/zane-tv/ZDesk"))
        assertFalse(OpalGuidePolicy.isAllowedExternalLinkUrl("https://evil.com@github.com/zane-tv/ZDesk"))
        assertFalse(OpalGuidePolicy.isAllowedExternalLinkUrl("https://evil.com/github.com"))
        assertFalse(OpalGuidePolicy.isAllowedExternalLinkUrl(""))
    }

    @Test
    fun parseGuideJsonMultiLocaleDoesNotLeakRootLanguageIntoPartialLocaleBlock() {
        val json = """
            {
              "schemaVersion": 2,
              "updatedAt": "2026-12-12",
              "headline": "Hướng dẫn sử dụng ZDesk",
              "subtitle": "Phụ đề tiếng Việt",
              "announcement": {
                "badge": "Điểm mới",
                "title": "Thông báo tiếng Việt",
                "body": "Nội dung tiếng Việt"
              },
              "sections": [
                {
                  "id": "features",
                  "title": "Tính năng",
                  "items": [{ "title": "Mục Việt", "body": "Mô tả Việt" }]
                }
              ],
              "links": [
                { "label": "Kho GitHub ZDesk", "url": "https://github.com/zane-tv/ZDesk", "action": "open_url" }
              ],
              "locales": {
                "en": {
                  "sections": [
                    {
                      "id": "features",
                      "title": "Core Features",
                      "items": [{ "title": "English Card", "body": "English Body" }]
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val en = OpalGuidePolicy.parseGuideJson(json, Locale.US)
        assertNotNull(en)
        assertEquals(2, en!!.schemaVersion)
        assertEquals("2026-12-12", en.updatedAt)
        assertEquals(OpalGuidePolicy.DEFAULT_GUIDE_EN.headline, en.headline)
        assertEquals(OpalGuidePolicy.DEFAULT_GUIDE_EN.subtitle, en.subtitle)
        assertNull("Omitted locale announcement must not inherit root Vietnamese announcement", en.announcement)
        assertEquals("Core Features", en.sections.first().title)
        assertEquals(OpalGuidePolicy.DEFAULT_GUIDE_EN.links, en.links)
    }

    @Test
    fun formatSourceLabelReflectsSyncStateAcrossLocales() {
        val vi = Locale.forLanguageTag("vi")
        assertEquals("Đang đồng bộ…", OpalGuidePolicy.formatSourceLabel(false, "", true, vi))
        assertEquals("Trực tuyến · 2026-12-12", OpalGuidePolicy.formatSourceLabel(true, "2026-12-12", false, vi))
        assertEquals("Đã đồng bộ", OpalGuidePolicy.formatSourceLabel(true, "", false, vi))
        assertEquals("Bản ngoại tuyến", OpalGuidePolicy.formatSourceLabel(false, "2026-12-12", false, vi))

        val en = Locale.US
        assertEquals("Syncing…", OpalGuidePolicy.formatSourceLabel(false, "", true, en))
        assertEquals("Live · 2026-12-12", OpalGuidePolicy.formatSourceLabel(true, "2026-12-12", false, en))
        assertEquals("Synced", OpalGuidePolicy.formatSourceLabel(true, "", false, en))
        assertEquals("Built-in offline", OpalGuidePolicy.formatSourceLabel(false, "2026-12-12", false, en))

        val zh = Locale.SIMPLIFIED_CHINESE
        assertEquals("同步云端…", OpalGuidePolicy.formatSourceLabel(false, "", true, zh))
        assertEquals("云端最新 · 2026-12-12", OpalGuidePolicy.formatSourceLabel(true, "2026-12-12", false, zh))
        assertEquals("云端已同步", OpalGuidePolicy.formatSourceLabel(true, "", false, zh))
        assertEquals("离线内置版", OpalGuidePolicy.formatSourceLabel(false, "2026-12-12", false, zh))
    }
}
