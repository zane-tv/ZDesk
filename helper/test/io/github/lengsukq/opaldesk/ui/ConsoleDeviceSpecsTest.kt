package io.github.lengsukq.opaldesk.ui

import io.github.lengsukq.opaldesk.search.ConsoleSearchCatalog
import io.github.lengsukq.opaldesk.search.OpalSpotlightEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsoleDeviceSpecsTest {

    @Test
    fun formatsModelHeadlineAndGbUsageCleanly() {
        assertEquals("OPPO PFEM10", DeviceSpecsFormatter.formatModelHeadline("OPPO", "PFEM10"))
        assertEquals("Google Pixel 9 Pro", DeviceSpecsFormatter.formatModelHeadline("Google", "Google Pixel 9 Pro"))
        assertEquals("Samsung SM-S928B", DeviceSpecsFormatter.formatModelHeadline("Samsung", "SM-S928B"))
        assertEquals("OPPO Find X5", DeviceSpecsFormatter.formatModelHeadline("OPPO", "OPPO Find X5"))

        assertEquals("12.0 GB", DeviceSpecsFormatter.formatGb(12288L))
        assertEquals("240 GB", DeviceSpecsFormatter.formatGb(245760L))
        assertEquals("—", DeviceSpecsFormatter.formatGb(0L))

        assertEquals("7.3 / 12.0 GB", DeviceSpecsFormatter.formatUsedOfTotalGb(7468L, 12288L))
        assertEquals("111 / 240 GB", DeviceSpecsFormatter.formatUsedOfTotalGb(113360L, 245760L))
        assertEquals(61, DeviceSpecsFormatter.usagePercent(7468L, 12288L))
        assertEquals(0f, DeviceSpecsFormatter.usageFraction(100L, 0L), 0.0001f)
    }

    @Test
    fun formatsBatteryResolutionAndMeminfoSnapshot() {
        assertEquals("82% · 34.2°C", DeviceSpecsFormatter.formatBatteryHeadline(82, 34.2))
        assertEquals("82%", DeviceSpecsFormatter.formatBatteryHeadline(82, null))
        assertEquals("34.2°C", DeviceSpecsFormatter.formatBatteryHeadline(-1, 34.2))
        assertEquals("—", DeviceSpecsFormatter.formatBatteryHeadline(-1, null))

        assertEquals("1440×3216", DeviceSpecsFormatter.formatResolution(1440, 3216))
        assertEquals("120 Hz", DeviceSpecsFormatter.formatRefreshHz(120))
        assertEquals("SM8450", DeviceSpecsFormatter.resolveSocModel("", "unknown", "SM8450"))

        val meminfo = """
            MemTotal:       12582912 kB
            MemFree:         1048576 kB
            MemAvailable:    4935680 kB
        """.trimIndent()
        assertEquals(12288L to 4820L, DeviceSpecsFormatter.parseProcMemInfoMb(meminfo))

        val snap = LocalDeviceSpecsSnapshot(ramTotalMb = 12288L, ramAvailMb = 4820L, storageTotalMb = 245760L, storageAvailMb = 132400L)
        assertEquals(7468L, snap.ramUsedMb)
        assertEquals(113360L, snap.storageUsedMb)
    }

    @Test
    fun spotlightCatalogFindsDeviceSpecsInEnglishAndVietnamese() {
        val items = ConsoleSearchCatalog.buildItems()
        for (query in listOf("specs", "ram", "storage", "thông số", "cấu hình máy")) {
            val results = OpalSpotlightEngine.search(items, query)
            assertTrue("Expected non-empty results for '$query'", results.isNotEmpty())
            assertEquals(
                "Query '$query' should resolve to DEVICE_SPECS",
                ConsoleSectionKeys.DEVICE_SPECS,
                results.first().item.sectionKey,
            )
        }
    }
}
