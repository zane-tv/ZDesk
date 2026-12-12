package io.github.lengsukq.opaldesk.search

import io.github.lengsukq.opaldesk.prefs.AppPrefs
import io.github.lengsukq.opaldesk.ui.ConsoleSectionKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpalSpotlightEngineTest {

    @Test
    fun `matches English and Vietnamese synonyms across Host Console catalog`() {
        val items = ConsoleSearchCatalog.buildItems(ConsoleSpotlightState(connected = true))

        val dpiResults = OpalSpotlightEngine.search(items, "large font")
        assertTrue("Expected PER_APP_DPI or FPS_DPI for 'large font'", dpiResults.any {
            it.item.sectionKey == ConsoleSectionKeys.PER_APP_DPI || it.item.sectionKey == ConsoleSectionKeys.FPS_DPI
        })
        val viDpiResults = OpalSpotlightEngine.search(items, "cỡ chữ")
        assertTrue("Expected PER_APP_DPI or FPS_DPI for 'cỡ chữ'", viDpiResults.any {
            it.item.sectionKey == ConsoleSectionKeys.PER_APP_DPI || it.item.sectionKey == ConsoleSectionKeys.FPS_DPI
        })

        val hyperOsResults = OpalSpotlightEngine.search(items, "hyperos")
        assertTrue("Expected ENGINE_LOWLEVEL for 'hyperos'", hyperOsResults.any {
            it.item.sectionKey == ConsoleSectionKeys.ENGINE_LOWLEVEL
        })

        val touchResults = OpalSpotlightEngine.search(items, "unresponsive")
        assertEquals(ConsoleSectionKeys.ENGINE_LOWLEVEL, touchResults.first().item.sectionKey)
        val viTouchResults = OpalSpotlightEngine.search(items, "khong bam duoc")
        assertEquals(ConsoleSectionKeys.ENGINE_LOWLEVEL, viTouchResults.first().item.sectionKey)

        val imeResults = OpalSpotlightEngine.search(items, "candidate")
        assertEquals(ConsoleSectionKeys.DEX_IME, imeResults.first().item.sectionKey)

        val resResults = OpalSpotlightEngine.search(items, "4k")
        assertEquals(ConsoleSectionKeys.CUSTOM_RESOLUTION, resResults.first().item.sectionKey)

        val tvResults = OpalSpotlightEngine.search(items, "hdmi")
        assertEquals(ConsoleSectionKeys.EXTERNAL_DISPLAY, tvResults.first().item.sectionKey)

        val otpResults = OpalSpotlightEngine.search(items, "otp")
        assertEquals(ConsoleSectionKeys.NOTIFICATIONS_COMPANION, otpResults.first().item.sectionKey)

        val callResults = OpalSpotlightEngine.search(items, "call")
        assertEquals(ConsoleSectionKeys.NOTIFICATIONS_COMPANION, callResults.first().item.sectionKey)
        val viCallResults = OpalSpotlightEngine.search(items, "cuộc gọi")
        assertEquals(ConsoleSectionKeys.NOTIFICATIONS_COMPANION, viCallResults.first().item.sectionKey)

        val slotResults = OpalSpotlightEngine.search(items, "slot")
        assertTrue(slotResults.any { it.item.sectionKey == ConsoleSectionKeys.SLOTS_AUTO_LAYOUT })
        assertTrue(slotResults.any { it.item.sectionKey == ConsoleSectionKeys.SLOTS_QUICK })

        val logResults = OpalSpotlightEngine.search(items, "diagnostic")
        assertTrue(logResults.any { it.item.sectionKey == ConsoleSectionKeys.DIAGNOSTICS_LOGS })
    }

    @Test
    fun `settings search opens its canonical section without executing maintenance actions`() {
        val sections = ConsoleSearchCatalog.buildSectionItems()
        for ((query, key) in mapOf(
            "uninstall" to ConsoleSectionKeys.MAINTENANCE,
            "stop engine" to ConsoleSectionKeys.MAINTENANCE,
            "dừng nhân" to ConsoleSectionKeys.MAINTENANCE,
            "English" to ConsoleSectionKeys.LANGUAGE,
            "Tiếng Việt" to ConsoleSectionKeys.LANGUAGE,
            "MCP" to ConsoleSectionKeys.AUTOMATION,
            "UHID" to ConsoleSectionKeys.ENGINE_LOWLEVEL,
        )) {
            val first = OpalSpotlightEngine.search(sections, query).first().item
            assertEquals(query, key, first.sectionKey)
            assertEquals(2, first.tabIndex)
        }
    }

    @Test
    fun `host action tiles stack for narrow windows and larger type`() {
        assertTrue(io.github.lengsukq.opaldesk.ui.stackHostActions(320f, 1f))
        assertFalse(io.github.lengsukq.opaldesk.ui.stackHostActions(340f, 1f))
        assertTrue(io.github.lengsukq.opaldesk.ui.stackHostActions(400f, 1.3f))
        assertFalse(io.github.lengsukq.opaldesk.ui.stackHostActions(720f, 2f))
    }

    @Test
    fun `matches initials and diacritic-insensitive Vietnamese queries across catalog and apps`() {
        val consoleItems = ConsoleSearchCatalog.buildItems()
        val dpgResults = OpalSpotlightEngine.search(consoleItems, "dpg")
        assertTrue("Expected CUSTOM_RESOLUTION for initials 'dpg'", dpgResults.any {
            it.item.sectionKey == ConsoleSectionKeys.CUSTOM_RESOLUTION
        })

        val imeResults = OpalSpotlightEngine.search(consoleItems, "ime")
        assertTrue("Expected DEX_IME for 'ime'", imeResults.any {
            it.item.sectionKey == ConsoleSectionKeys.DEX_IME
        })

        // Built-in Latin & Vietnamese diacritic-folded initial extraction
        assertEquals("dpg", OpalSpotlightEngine.extractPinyinInitials("Độ phân giải"))
        assertEquals("zds", OpalSpotlightEngine.extractPinyinInitials("ZDesk Settings"))
        val appItems = listOf(
            SpotlightItem(
                id = "app:com.android.settings",
                category = SpotlightCategory.APP,
                title = "Cài đặt hệ thống",
                subtitle = "com.android.settings",
            ),
            SpotlightItem(
                id = "app:com.android.chrome",
                category = SpotlightCategory.APP,
                title = "Trình duyệt Chrome",
                subtitle = "com.android.chrome",
            ),
        )
        val unaccentedResults = OpalSpotlightEngine.search(appItems, "cai dat")
        assertEquals(1, unaccentedResults.size)
        assertEquals("app:com.android.settings", unaccentedResults.first().item.id)

        val initialResults = OpalSpotlightEngine.search(appItems, "cdht")
        assertEquals(1, initialResults.size)
        assertEquals("app:com.android.settings", initialResults.first().item.id)
    }

    @Test
    fun `enforces multi-token AND semantics`() {
        val items = ConsoleSearchCatalog.buildItems()

        val matched = OpalSpotlightEngine.search(items, "xiaomi unresponsive")
        assertTrue(matched.isNotEmpty())
        assertEquals(ConsoleSectionKeys.ENGINE_LOWLEVEL, matched.first().item.sectionKey)

        val matchedRes = OpalSpotlightEngine.search(items, "4k refresh")
        assertTrue(matchedRes.isNotEmpty())
        assertEquals(ConsoleSectionKeys.CUSTOM_RESOLUTION, matchedRes.first().item.sectionKey)

        val unmatched = OpalSpotlightEngine.search(items, "xiaomi nonexistentxyz")
        assertTrue("Multi-token AND must exclude partial token matches", unmatched.isEmpty())
    }

    @Test
    fun `prioritizes running windows over cold apps on identical match`() {
        val items = listOf(
            SpotlightItem(
                id = "app:com.android.chrome",
                category = SpotlightCategory.APP,
                title = "Chrome",
                subtitle = "com.android.chrome",
            ),
            SpotlightItem(
                id = "win:42",
                category = SpotlightCategory.RUNNING_WINDOW,
                title = "Chrome",
                subtitle = "Active · 1920x1080",
            ),
        )
        val results = OpalSpotlightEngine.search(items, "chrome")
        assertEquals(2, results.size)
        assertEquals(SpotlightCategory.RUNNING_WINDOW, results[0].item.category)
        assertEquals("win:42", results[0].item.id)
        assertEquals(SpotlightCategory.APP, results[1].item.category)
    }

    @Test
    fun `scores exact prefix ahead of substring ahead of pinyin ahead of keyword ahead of subtitle ahead of fuzzy`() {
        val items = listOf(
            SpotlightItem(id = "fuzzy", category = SpotlightCategory.CONSOLE_SECTION, title = "Sample Panel"),
            SpotlightItem(id = "subtitle", category = SpotlightCategory.CONSOLE_SECTION, title = "Other Panel", subtitle = "splendid mode"),
            SpotlightItem(id = "keyword", category = SpotlightCategory.CONSOLE_SECTION, title = "Alpha Panel", keywords = listOf("splx")),
            SpotlightItem(id = "pinyin", category = SpotlightCategory.CONSOLE_SECTION, title = "Beta Panel", pinyinInitials = "spl"),
            SpotlightItem(id = "substring", category = SpotlightCategory.CONSOLE_SECTION, title = "My Spl Tool"),
            SpotlightItem(id = "prefix", category = SpotlightCategory.CONSOLE_SECTION, title = "Split Screen"),
        )
        val results = OpalSpotlightEngine.search(items, "spl")
        assertEquals(
            listOf("prefix", "substring", "pinyin", "keyword", "subtitle", "fuzzy"),
            results.map { it.item.id },
        )
    }

    @Test
    fun `boosts recent items on both empty and active queries and persists max 5 recents`() {
        val items = listOf(
            SpotlightItem(id = "a", category = SpotlightCategory.CONSOLE_SECTION, title = "Display Alpha", pinned = true),
            SpotlightItem(id = "b", category = SpotlightCategory.CONSOLE_SECTION, title = "Display Beta", pinned = true),
            SpotlightItem(id = "c", category = SpotlightCategory.CONSOLE_SECTION, title = "Display Gamma", pinned = false),
        )

        // Empty query returns recents first in exact recency order, followed by pinned items
        val emptyResults = OpalSpotlightEngine.search(items, "   ", recentIds = listOf("c", "b"))
        assertEquals(listOf("c", "b", "a"), emptyResults.map { it.item.id })

        // Active query boosts recent item over equally matched non-recent item
        val activeResults = OpalSpotlightEngine.search(items, "display", recentIds = listOf("c"))
        assertEquals("c", activeResults.first().item.id)

        // AppPrefs recents ring buffer deduplicates, moves to front, and caps at 5
        var recents = emptyList<String>()
        listOf("id1", "id2", "id3", "id4", "id5", "id6", "id3").forEach { id ->
            recents = AppPrefs.updateSpotlightRecents(recents, id)
        }
        assertEquals(listOf("id3", "id6", "id5", "id4", "id2"), recents)
        assertEquals(recents, AppPrefs.parseSpotlightRecents(recents.joinToString(",")))
    }

    @Test
    fun `console and dex catalogs satisfy integrity invariants`() {
        val consoleItems = ConsoleSearchCatalog.buildItems(ConsoleSpotlightState(connected = true))
        assertTrue("Console catalog should have at least 25 items", consoleItems.size >= 25)
        assertEquals("All Console item IDs must be unique", consoleItems.size, consoleItems.map { it.id }.toSet().size)
        consoleItems.forEach { item ->
            assertTrue("Blank id", item.id.isNotBlank())
            assertTrue("Blank title for ${item.id}", item.title.isNotBlank())
        }

        val consoleSections = consoleItems.filter { it.category == SpotlightCategory.CONSOLE_SECTION }
        val coveredKeys = HashSet<String>()
        consoleSections.forEach { section ->
            val tab = section.tabIndex
            val key = section.sectionKey
            assertTrue("Invalid tabIndex $tab for ${section.id}", tab != null && tab in 0..4)
            assertTrue("Missing sectionKey for ${section.id}", !key.isNullOrBlank())
            assertTrue("Unknown sectionKey $key", key in ConsoleSectionKeys.ALL_KEYS)
            assertTrue("Duplicate sectionKey $key", coveredKeys.add(key!!))
        }
        assertEquals(
            "Every ConsoleSectionKeys constant must be registered in ConsoleSearchCatalog",
            ConsoleSectionKeys.ALL_KEYS,
            coveredKeys,
        )
        assertEquals(4, consoleSections.single { it.sectionKey == ConsoleSectionKeys.PLUGINS }.tabIndex)

        val dexItems = DexCommandCatalog.buildItems(DexSpotlightState(openWindowCount = 3, hasFocusedWindow = true))
        assertTrue("DeX command catalog should have at least 20 items", dexItems.size >= 20)
        assertEquals("All DeX command IDs must be unique", dexItems.size, dexItems.map { it.id }.toSet().size)
        dexItems.forEach { cmd ->
            assertEquals(SpotlightCategory.DEX_ACTION, cmd.category)
            assertTrue("Blank title for ${cmd.id}", cmd.title.isNotBlank())
            assertFalse("DeX command should not set invalid tabIndex", cmd.tabIndex != null)
        }
    }
}
