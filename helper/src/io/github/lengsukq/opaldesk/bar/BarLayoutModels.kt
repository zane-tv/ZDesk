package io.github.lengsukq.opaldesk.bar

import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy

enum class BarKind { TOP, WINDOW, DOCK }
enum class BarRegion { LEFT, CENTER, RIGHT }

data class BarItem(val id: String, val visible: Boolean = true)
data class BarZone(val visible: Boolean = true, val items: List<BarItem> = emptyList())
data class BarLayout(val zones: Map<BarRegion, BarZone>) {
    fun zone(region: BarRegion): BarZone = zones[region] ?: BarZone()
    fun visibleItems(region: BarRegion): List<String> = zone(region).let { z ->
        if (z.visible) z.items.filter { it.visible }.map { it.id } else emptyList()
    }
    fun visibleItems(): List<String> = BarRegion.entries.flatMap(::visibleItems)
    fun changeZone(region: BarRegion, change: (BarZone) -> BarZone) =
        copy(zones = zones + (region to change(zone(region))))
    fun move(id: String, region: BarRegion, index: Int): BarLayout {
        val item = zones.values.flatMap { it.items }.firstOrNull { it.id == id } ?: BarItem(id)
        val clean = remove(id)
        return clean.changeZone(region) { z ->
            z.copy(items = z.items.toMutableList().apply { add(index.coerceIn(0, size), item) })
        }
    }
    fun remove(id: String): BarLayout = copy(zones = zones.mapValues { (_, z) ->
        z.copy(items = z.items.filterNot { it.id == id })
    })
    fun setItemVisible(id: String, visible: Boolean): BarLayout = copy(zones = zones.mapValues { (_, z) ->
        z.copy(items = z.items.map { if (it.id == id) it.copy(visible = visible) else it })
    })
}

data class BarComponent(val id: String, val zh: String, val en: String, val vi: String = en) {
    fun label(isZh: Boolean = false): String = OpalLocalePolicy.pick(vi = vi, en = en)
}

/** Persisted component IDs must remain stable across layout upgrades. */
internal object BarComponentId {
    const val APPS = "apps"
    const val SEARCH = "search"
    const val CONTROL = "control"
    const val PINNED = "pinned"
    const val WIDGETS = "widgets"
    const val SHELF = "shelf"
    const val SETTINGS = "settings"
    const val KEYBOARD = "keyboard"
    const val NOTIFICATION = "notification"
    const val TILE = "tile"
    const val DESKTOP = "desktop"
    const val EXPOSE = "expose"
    const val COLLAPSE = "collapse"
    const val CLOSE = "close"
    const val MINIMIZE = "minimize"
    const val FULLSCREEN = "fullscreen"
    const val BACK = "back"
    const val DPI = "dpi"
    const val MORE = "more"
    const val ICON = "icon"
    const val TITLE = "title"
}

object BarComponentRegistry {
    private fun c(id: String, en: String, vi: String = en) = BarComponent(id = id, zh = en, en = en, vi = vi)
    private val components = mapOf(
        BarKind.TOP to listOf(
            c("brand", "Brand menu", "Trình đơn ZDesk"),
            c(BarComponentId.APPS, "Apps", "Ngăn ứng dụng"),
            c(BarComponentId.EXPOSE, "Overview", "Tổng quan cửa sổ"),
            c(BarComponentId.TITLE, "Current app", "Ứng dụng hiện tại"),
            c("slot", "Workspace", "Hồ sơ bàn làm việc"),
            c(BarComponentId.TILE, "Tiling", "Chia cửa sổ"),
            c(BarComponentId.FULLSCREEN, "Fullscreen", "Toàn màn hình"),
            c(BarComponentId.DPI, "DPI", "DPI"),
            c(BarComponentId.SEARCH, "Search", "Tìm kiếm"),
            c("screen", "Phone screen", "Màn hình điện thoại"),
            c("trackpad", "Trackpad", "Bàn di chuột"),
            c(BarComponentId.NOTIFICATION, "Notifications", "Trung tâm thông báo"),
            c("wifi", "Network", "Mạng"),
            c("battery", "Battery", "Pin"),
            c(BarComponentId.CONTROL, "Control Center", "Trung tâm điều khiển"),
            c("clock", "Date & time", "Ngày & giờ"),
        ),
        BarKind.WINDOW to listOf(
            c(BarComponentId.CLOSE, "Close", "Đóng"),
            c(BarComponentId.MINIMIZE, "Minimize", "Thu nhỏ"),
            c(BarComponentId.FULLSCREEN, "Fullscreen", "Toàn màn hình"),
            c(BarComponentId.BACK, "Back", "Quay lại"),
            c(BarComponentId.ICON, "App icon", "Biểu tượng ứng dụng"),
            c(BarComponentId.TITLE, "App title", "Tiêu đề cửa sổ"),
            c(BarComponentId.DPI, "DPI", "DPI"),
            c(BarComponentId.MORE, "More actions", "Thêm tùy chọn"),
        ),
        BarKind.DOCK to listOf(
            c(BarComponentId.APPS, "Apps", "Ngăn ứng dụng"),
            c(BarComponentId.SEARCH, "Search", "Tìm kiếm"),
            c(BarComponentId.CONTROL, "Control Center", "Trung tâm điều khiển"),
            c(BarComponentId.PINNED, "Pinned & running apps", "Ứng dụng ghim & đang mở"),
            c(BarComponentId.WIDGETS, "Dock widgets", "Tiện ích thanh ứng dụng"),
            c(BarComponentId.SHELF, "File shelf", "Khay tệp"),
            c(BarComponentId.SETTINGS, "ZDesk Settings", "Cài đặt ZDesk"),
            c(BarComponentId.KEYBOARD, "Keyboard", "Bàn phím"),
            c(BarComponentId.NOTIFICATION, "Notifications", "Trung tâm thông báo"),
            c(BarComponentId.TILE, "Tiling", "Chia cửa sổ"),
            c(BarComponentId.DESKTOP, "Show desktop", "Hiện màn hình chính"),
            c(BarComponentId.EXPOSE, "Overview", "Tổng quan cửa sổ"),
            c(BarComponentId.COLLAPSE, "Collapse orb", "Thu gọn thành nút nổi"),
        ),
    )
    fun dockAppId(key: String) = "app:$key"
    private val appKeyPattern = Regex("[A-Za-z0-9_.]+(?:#u[1-9][0-9]*)?")
    fun dockAppKey(id: String): String? = id.takeIf { it.startsWith("app:") }
        ?.removePrefix("app:")?.takeIf { it.length <= 512 && appKeyPattern.matches(it) }
    fun items(kind: BarKind): List<BarComponent> = components.getValue(kind)
    fun explicitDockApps(layout: BarLayout): Set<String> = layout.zones.values
        .flatMap { it.items }.mapNotNull { dockAppKey(it.id) }.toSet()
    fun dockAppsForItem(id: String, explicit: Set<String>, pinned: Set<String>, entries: List<String>): List<String> =
        if (id == BarComponentId.PINNED) entries.filterNot { it in explicit && it in pinned }
        else dockAppKey(id)?.takeIf { it in pinned && it in entries }?.let(::listOf).orEmpty()
    fun default(kind: BarKind, swapped: Boolean = false): BarLayout {
        val zones = when (kind) {
            BarKind.TOP -> listOf(listOf("brand",BarComponentId.APPS,BarComponentId.EXPOSE), listOf(BarComponentId.TITLE,"slot",BarComponentId.TILE,BarComponentId.FULLSCREEN,BarComponentId.DPI), listOf(BarComponentId.SEARCH,"screen","trackpad",BarComponentId.NOTIFICATION,"wifi","battery",BarComponentId.CONTROL,"clock"))
            BarKind.WINDOW -> if (swapped) listOf(listOf(BarComponentId.BACK,BarComponentId.DPI,BarComponentId.MORE), listOf(BarComponentId.ICON,BarComponentId.TITLE), listOf(BarComponentId.MINIMIZE,BarComponentId.FULLSCREEN,BarComponentId.CLOSE))
                else listOf(listOf(BarComponentId.CLOSE,BarComponentId.MINIMIZE,BarComponentId.FULLSCREEN,BarComponentId.BACK), listOf(BarComponentId.ICON,BarComponentId.TITLE), listOf(BarComponentId.DPI,BarComponentId.MORE))
            BarKind.DOCK -> listOf(listOf(BarComponentId.APPS,BarComponentId.SEARCH,BarComponentId.CONTROL), listOf(BarComponentId.PINNED,BarComponentId.WIDGETS), listOf(BarComponentId.SHELF,BarComponentId.SETTINGS,BarComponentId.KEYBOARD,BarComponentId.NOTIFICATION,BarComponentId.TILE,BarComponentId.DESKTOP,BarComponentId.EXPOSE,BarComponentId.COLLAPSE))
        }
        return BarLayout(BarRegion.entries.zip(zones.map { BarZone(items = it.map(::BarItem)) }).toMap())
    }
    /** Unknown ids are ignored; first occurrence wins. Hidden items retain their positions. */
    fun sanitize(kind: BarKind, layout: BarLayout): BarLayout {
        val allowed = items(kind).map { it.id }.toSet()
        val seen = mutableSetOf<String>()
        return BarLayout(BarRegion.entries.associateWith { region ->
            layout.zone(region).let { z -> z.copy(items = z.items.filter { (it.id in allowed || (kind == BarKind.DOCK && dockAppKey(it.id) != null)) && seen.add(it.id) }) }
        })
    }
    fun requiresRecovery(kind: BarKind, layout: BarLayout): Boolean = when (kind) {
        BarKind.TOP -> layout.visibleItems().none { it == "brand" || it == BarComponentId.CONTROL }
        BarKind.WINDOW -> BarComponentId.MORE !in layout.visibleItems() || listOf(BarComponentId.CLOSE,BarComponentId.MINIMIZE,BarComponentId.FULLSCREEN).any { it !in layout.visibleItems() }
        BarKind.DOCK -> BarComponentId.CONTROL !in layout.visibleItems() && BarComponentId.SETTINGS !in layout.visibleItems()
    }
}
