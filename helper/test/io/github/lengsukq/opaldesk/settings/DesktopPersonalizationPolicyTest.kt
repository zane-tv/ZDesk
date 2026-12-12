package io.github.lengsukq.opaldesk.settings

import io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs
import io.github.lengsukq.opaldesk.prefs.DesktopThemeConfig
import io.github.lengsukq.opaldesk.prefs.DesktopAccent
import io.github.lengsukq.opaldesk.prefs.DesktopIconStyle
import io.github.lengsukq.opaldesk.compositor.StageSnapPolicy
import org.junit.Assert.*
import org.junit.Test

class DesktopPersonalizationPolicyTest {
    @Test fun existingDefaultsRemainUnchanged() {
        val config = DesktopThemeConfig()
        assertEquals(DesktopAccent.DEFAULT, config.accent)
        assertEquals(DesktopIconStyle.NATIVE, config.iconStyle)
        assertEquals(1f, config.localUiScale, 0.0001f)
        assertFalse(config.desktopGestures)
        assertFalse(config.externalNavigationGestures)
        assertFalse(config.externalFourFingerExit)
        assertEquals(8, config.externalNavigationEdgeDp)
    }

    @Test fun consolidatedSettingsSearchPointsToTheirSingleDesktopCategory() {
        val restore = DexSettingsSearchIndex.search("Auto-restore Desktop Layout")
        assertEquals(1, restore.size)
        assertEquals(DexSettingsCategory.APPEARANCE, restore.single().category)
        assertEquals(DexSettingsCategory.APPEARANCE, DexSettingsSearchIndex.search("Tự khôi phục bố cục Bàn làm việc").single().category)
        assertEquals(DexSettingsCategory.DOCK, DexSettingsSearchIndex.search("Show Top Menu Bar").single().category)
        assertEquals(DexSettingsCategory.DOCK, DexSettingsSearchIndex.search("Hiển thị Thanh trạng thái trên").single().category)
        assertEquals(DexSettingsCategory.DOCK, DexSettingsSearchIndex.search("Show Dock").first().category)
        assertEquals(DexSettingsCategory.DISPLAY_CAST, DexSettingsSearchIndex.search("Auto-Enter DeX on Launch").single().category)
        assertEquals(DexSettingsCategory.DISPLAY_CAST, DexSettingsSearchIndex.search("Tự vào Bàn làm việc khi mở ứng dụng").single().category)
        assertTrue(DexSettingsSearchIndex.search("removed-legacy-layout-entry").isEmpty())
        assertTrue(DexSettingsSearchIndex.search("removed-legacy-external-dex-entry").isEmpty())
        assertEquals(DexSettingsCategory.INPUT_IME, DexSettingsSearchIndex.search("Native Peripheral Routing").single().category)
        assertEquals(DexSettingsCategory.INPUT_IME, DexSettingsSearchIndex.search("External Navigation Gestures").single().category)
    }

    @Test fun scaleIsBoundedAndNonFiniteValuesFallBack() {
        assertEquals(.5f, DesktopThemePrefs.sanitizeScale(.1f), .0001f)
        assertEquals(2.5f, DesktopThemePrefs.sanitizeScale(10f), .0001f)
        assertEquals(1f, DesktopThemePrefs.sanitizeScale(Float.NaN), .0001f)
    }

    @Test fun settingsSearchFindsActualControlsInBothLanguages() {
        assertEquals(DexSettingsCategory.WINDOWS, DexSettingsSearchIndex.search("Stage Manager").first().category)
        assertEquals(DexSettingsCategory.WINDOWS, DexSettingsSearchIndex.search("Điều phối tác vụ").first().category)
        assertEquals(DexSettingsCategory.WINDOWS, DexSettingsSearchIndex.search("dieu phoi tac vu").first().category)
        assertEquals(DexSettingsCategory.THEME, DexSettingsSearchIndex.search("app icon style").first().category)
        assertTrue(DexSettingsSearchIndex.search("DPI").any { it.titleEn == "Window DPI Scale" })
        assertTrue(DexSettingsSearchIndex.search("no matching setting xyz").isEmpty())
    }

    @Test fun stageCenterSnapIsBounded() {
        assertTrue(StageSnapPolicy.isCenterTarget(500f, 300f, 1000, 600))
        assertFalse(StageSnapPolicy.isCenterTarget(200f, 300f, 1000, 600))
        assertFalse(StageSnapPolicy.isCenterTarget(500f, 20f, 1000, 600))
        assertFalse(StageSnapPolicy.isCenterTarget(0f, 0f, 0, 0))
    }
}
