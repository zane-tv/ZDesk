package io.github.lengsukq.opaldesk

import io.github.lengsukq.opaldesk.guide.OpalFaqCatalog
import io.github.lengsukq.opaldesk.guide.OpalFaqCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class OpalFaqCatalogTest {

    @Test
    fun catalogIsNonEmptyAndPinnedFirstEntryCoversUsbDebuggingTouchTroubleshooting() {
        val viLocale = Locale.forLanguageTag("vi")
        val viEntries = OpalFaqCatalog.entries(viLocale)
        val zhEntries = OpalFaqCatalog.entries(Locale.SIMPLIFIED_CHINESE)
        val enEntries = OpalFaqCatalog.entries(Locale.US)

        assertTrue("Expected at least 8 VI FAQ entries", viEntries.size >= 8)
        assertTrue("Expected at least 8 ZH FAQ entries", zhEntries.size >= 8)
        assertTrue("Expected at least 8 EN FAQ entries", enEntries.size >= 8)

        val viFirst = viEntries.first()
        assertEquals(OpalFaqCatalog.ID_TOUCH_UNRESPONSIVE, viFirst.id)
        assertEquals(OpalFaqCategory.TOUCH_INPUT, viFirst.category)
        val viJoined = (listOf(viFirst.question, viFirst.summary) + viFirst.steps).joinToString(" ")
        assertTrue("VI first FAQ must mention Gỡ lỗi USB", viJoined.contains("Gỡ lỗi USB"))
        assertTrue("VI first FAQ must mention Cài đặt bảo mật", viJoined.contains("Cài đặt bảo mật"))
        assertTrue("VI first FAQ must mention Tắt giám sát quyền", viJoined.contains("Tắt giám sát quyền"))

        val zhFirst = zhEntries.first()
        assertEquals(OpalFaqCatalog.ID_TOUCH_UNRESPONSIVE, zhFirst.id)
        assertEquals(OpalFaqCategory.TOUCH_INPUT, zhFirst.category)
        val zhJoined = (listOf(zhFirst.question, zhFirst.summary) + zhFirst.steps).joinToString(" ")
        assertTrue("ZH first FAQ must mention USB 调试", zhJoined.contains("USB 调试"))
        assertTrue("ZH first FAQ must mention 安全设置", zhJoined.contains("安全设置"))
        assertTrue("ZH first FAQ must mention 禁止权限监控", zhJoined.contains("禁止权限监控"))
        assertTrue("ZH first FAQ must mention 触控 or 点击", zhJoined.contains("触控") && zhJoined.contains("点击"))

        val enFirst = enEntries.first()
        assertEquals(OpalFaqCatalog.ID_TOUCH_UNRESPONSIVE, enFirst.id)
        assertEquals(OpalFaqCategory.TOUCH_INPUT, enFirst.category)
        val enJoined = (listOf(enFirst.question, enFirst.summary) + enFirst.steps).joinToString(" ")
        assertTrue("EN first FAQ must mention USB Debugging", enJoined.contains("USB Debugging"))
        assertTrue("EN first FAQ must mention Security Settings", enJoined.contains("Security Settings"))
        assertTrue("EN first FAQ must mention Disable Permission Monitoring", enJoined.contains("Disable Permission Monitoring"))
    }

    @Test
    fun triLocaleCatalogsHaveSymmetricIdsCategoriesAndCompleteContent() {
        val viLocale = Locale.forLanguageTag("vi-VN")
        val vi = OpalFaqCatalog.entries(viLocale)
        val zh = OpalFaqCatalog.entries(Locale.CHINA)
        val en = OpalFaqCatalog.entries(Locale.ENGLISH)

        assertEquals(zh.size, en.size)
        assertEquals(zh.size, vi.size)
        assertEquals(zh.map { it.id }, en.map { it.id })
        assertEquals(zh.map { it.id }, vi.map { it.id })
        assertEquals(zh.map { it.category }, en.map { it.category })
        assertEquals(zh.map { it.category }, vi.map { it.category })
        assertEquals(zh.size, zh.map { it.id }.toSet().size)

        for (entry in vi + zh + en) {
            assertTrue("id must not be blank", entry.id.isNotBlank())
            assertTrue("category must not be ALL", entry.category != OpalFaqCategory.ALL)
            assertTrue("question must not be blank for ${entry.id}", entry.question.isNotBlank())
            assertTrue("summary must not be blank for ${entry.id}", entry.summary.isNotBlank())
            assertTrue("steps must not be empty for ${entry.id}", entry.steps.size >= 3)
            assertTrue("all steps must be non-blank for ${entry.id}", entry.steps.all { it.isNotBlank() })
            assertTrue("keywords must not be empty for ${entry.id}", entry.keywords.isNotEmpty())
            assertFalse("No OpalDesk brand residue in FAQ ${entry.id}", entry.steps.any { it.contains("OpalDesk") })
        }

        for (cat in OpalFaqCategory.entries.filter { it != OpalFaqCategory.ALL }) {
            assertTrue("Category $cat should have at least 1 VI entry", vi.any { it.category == cat })
            assertTrue("Category $cat should have at least 1 ZH entry", zh.any { it.category == cat })
            assertTrue("Category $cat should have at least 1 EN entry", en.any { it.category == cat })
            assertTrue(cat.label(viLocale).isNotBlank())
            assertTrue(cat.label(Locale.SIMPLIFIED_CHINESE).isNotBlank())
            assertTrue(cat.label(Locale.US).isNotBlank())
        }
    }

    @Test
    fun localeSelectionFollowsVietnameseAndChineseAndFallsBackToEnglish() {
        val vi = Locale.forLanguageTag("vi")
        val viVn = Locale.forLanguageTag("vi-VN")
        assertTrue(OpalFaqCatalog.isVietnameseLocale(vi))
        assertTrue(OpalFaqCatalog.isVietnameseLocale(viVn))
        assertFalse(OpalFaqCatalog.isVietnameseLocale(Locale.SIMPLIFIED_CHINESE))
        assertFalse(OpalFaqCatalog.isVietnameseLocale(Locale.ENGLISH))

        assertTrue(OpalFaqCatalog.isChineseLocale(Locale.SIMPLIFIED_CHINESE))
        assertTrue(OpalFaqCatalog.isChineseLocale(Locale.TRADITIONAL_CHINESE))
        assertFalse(OpalFaqCatalog.isChineseLocale(vi))
        assertFalse(OpalFaqCatalog.isChineseLocale(Locale.ENGLISH))
        assertFalse(OpalFaqCatalog.isChineseLocale(Locale.JAPAN))

        assertEquals(OpalFaqCatalog.VI_ENTRIES, OpalFaqCatalog.entries(vi))
        assertEquals(OpalFaqCatalog.VI_ENTRIES, OpalFaqCatalog.entries(viVn))
        assertEquals(OpalFaqCatalog.ZH_ENTRIES, OpalFaqCatalog.entries(Locale.CHINA))
        assertEquals(OpalFaqCatalog.EN_ENTRIES, OpalFaqCatalog.entries(Locale.US))
        assertEquals(OpalFaqCatalog.EN_ENTRIES, OpalFaqCatalog.entries(Locale.JAPAN))
    }

    @Test
    fun categoryAndKeywordFilteringWorkAccurately() {
        val viLocale = Locale.forLanguageTag("vi")
        val viAudioHits = OpalFaqCatalog.search(
            query = "tách âm thanh",
            category = OpalFaqCategory.CAST_CONNECTION,
            locale = viLocale,
        )
        assertEquals(listOf(OpalFaqCatalog.ID_AUDIO_ROUTING), viAudioHits.map { it.id })

        val viAsciiAudioHits = OpalFaqCatalog.search(
            query = "tach am thanh",
            category = OpalFaqCategory.CAST_CONNECTION,
            locale = viLocale,
        )
        assertEquals(listOf(OpalFaqCatalog.ID_AUDIO_ROUTING), viAsciiAudioHits.map { it.id })

        val viAsciiTouchHits = OpalFaqCatalog.search(
            query = "go loi usb",
            locale = viLocale,
        )
        assertEquals(listOf(OpalFaqCatalog.ID_TOUCH_UNRESPONSIVE), viAsciiTouchHits.map { it.id })

        val touchOnly = OpalFaqCatalog.search(
            category = OpalFaqCategory.TOUCH_INPUT,
            locale = Locale.SIMPLIFIED_CHINESE,
        )
        assertTrue(touchOnly.isNotEmpty())
        assertTrue(touchOnly.all { it.category == OpalFaqCategory.TOUCH_INPUT })
        assertEquals(OpalFaqCatalog.ID_TOUCH_UNRESPONSIVE, touchOnly.first().id)

        val hijackHits = OpalFaqCatalog.search(
            query = "侧键 录制",
            locale = Locale.SIMPLIFIED_CHINESE,
        )
        assertEquals(listOf(OpalFaqCatalog.ID_CUSTOM_KEY_MOUSE_HIJACK), hijackHits.map { it.id })

        val imeHits = OpalFaqCatalog.search(
            query = "锁定输入法",
            locale = Locale.SIMPLIFIED_CHINESE,
        )
        assertEquals(listOf(OpalFaqCatalog.ID_DEX_IME_KEYBOARD), imeHits.map { it.id })

        val enDpiHits = OpalFaqCatalog.search(
            query = "dpi overscan",
            category = OpalFaqCategory.DISPLAY_ACTIVATION,
            locale = Locale.ENGLISH,
        )
        assertEquals(listOf(OpalFaqCatalog.ID_APP_ASPECT_DPI), enDpiHits.map { it.id })

        val wrongCategoryHits = OpalFaqCatalog.search(
            query = "dpi",
            category = OpalFaqCategory.CAST_CONNECTION,
            locale = Locale.ENGLISH,
        )
        assertTrue(wrongCategoryHits.isEmpty())

        val noHits = OpalFaqCatalog.search(
            query = "nonexistent_xyz_token_999",
            locale = Locale.SIMPLIFIED_CHINESE,
        )
        assertTrue(noHits.isEmpty())
    }
}
