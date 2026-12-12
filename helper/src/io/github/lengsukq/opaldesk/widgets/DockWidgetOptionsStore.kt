package io.github.lengsukq.opaldesk.widgets

import android.content.Context
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Per-type display preferences for the Dock smart stack, independent of desktop instances. */
internal object DockWidgetOptionsStore {
    private const val PREFS = "opaldesk_dock_widget_options"
    private val state = MutableStateFlow<Map<String, Int>>(emptyMap())
    private var initialized = false

    @Synchronized
    fun observe(context: Context): StateFlow<Map<String, Int>> {
        if (!initialized) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            state.value = DockWidgetType.entries.associate { it.id to prefs.getInt(it.id, 0).coerceIn(0,1) }
            initialized = true
        }
        return state
    }

    @Synchronized
    fun set(context: Context, type: DockWidgetType, index: Int) {
        observe(context)
        val safe = index.coerceIn(0,1)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(type.id, safe).apply()
        state.value = state.value + (type.id to safe)
    }

    fun labels(type: DockWidgetType, isZh: Boolean): List<String> {
        val isVi = OpalLocalePolicy.isVietnamese()
        return when (type) {
            DockWidgetType.PERF_POWER -> if (isVi) listOf("Ưu tiên GPU", "RAM") else listOf("GPU first", "RAM")
            DockWidgetType.TIME_STATUS_COMBO -> if (isVi) listOf("Tải CPU", "Nhiệt độ pin") else listOf("CPU load", "Battery temp")
            DockWidgetType.BATTERY_CHARGE -> if (isVi) listOf("Nhiệt độ", "Trạng thái sạc") else listOf("Temperature", "Charge state")
            DockWidgetType.MINI_MEDIA -> if (isVi) listOf("3 nút", "2 nút") else listOf("3 controls", "2 controls")
            DockWidgetType.TALLY -> if (isVi) listOf("Bước: 1", "Bước: 5") else listOf("Step: 1", "Step: 5")
            DockWidgetType.TIME_WEATHER -> listOf("°C", "°F")
            DockWidgetType.NET_FPS -> if (isVi) listOf("Tần số quét", "Mạng") else listOf("Refresh rate", "Network")
        }
    }
}
