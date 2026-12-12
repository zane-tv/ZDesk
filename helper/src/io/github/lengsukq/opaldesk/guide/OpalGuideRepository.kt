package io.github.lengsukq.opaldesk.guide

import android.content.Context
import io.github.lengsukq.opaldesk.diagnostics.OpalLogStore
import io.github.lengsukq.opaldesk.prefs.AppPrefs
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.update.AppUpdateLogic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class OpalGuideAnnouncement(
    val badge: String,
    val title: String,
    val body: String,
)

data class OpalGuideItem(
    val badge: String,
    val accent: String,
    val title: String,
    val body: String,
    val action: String = "",
    val actionLabel: String = "",
    val url: String = "",
)

data class OpalGuideSection(
    val id: String,
    val title: String,
    val items: List<OpalGuideItem>,
)

data class OpalGuideLink(
    val label: String,
    val url: String,
    val action: String,
)

data class OpalGuideDocument(
    val schemaVersion: Int,
    val updatedAt: String,
    val headline: String,
    val subtitle: String,
    val announcement: OpalGuideAnnouncement?,
    val sections: List<OpalGuideSection>,
    val links: List<OpalGuideLink>,
)

data class OpalGuideUiState(
    val document: OpalGuideDocument = OpalGuidePolicy.defaultGuideForLocale(),
    val fromRemote: Boolean = false,
    val refreshing: Boolean = false,
    val lastError: String = "",
)

/**
 * Pure-JVM testable parser, host allowlist, multi-route fetch strategy, and built-in offline
 * multi-language fallbacks (`vi`, `en`, `zh`) for ZDesk's hot-updateable Feature Guide (`site/guide.json`).
 */
object OpalGuidePolicy {
    const val GITHUB_REPO_URL = "https://github.com/zane-tv/ZDesk"
    const val GITHUB_RELEASES_URL = "https://github.com/zane-tv/ZDesk/releases"
    const val GITHUB_ISSUES_URL = "https://github.com/zane-tv/ZDesk/issues"
    const val GITHUB_PAGES_HOME_URL = "https://zane-tv.github.io/ZDesk/"
    const val GITHUB_PAGES_GUIDE_URL = "https://zane-tv.github.io/ZDesk/guide.json"
    const val RAW_GITHUB_GUIDE_URL =
        "https://raw.githubusercontent.com/zane-tv/ZDesk/main/site/guide.json"

    const val ACTION_OPEN_SHORTCUTS = "open_shortcuts"
    const val ACTION_OPEN_DPI = "open_dpi"
    const val ACTION_OPEN_TILING = "open_tiling"
    const val ACTION_OPEN_DOCK_SETTINGS = "open_dock_settings"
    const val ACTION_OPEN_CONTROL_CENTER = "open_control_center"
    const val ACTION_OPEN_CONSOLE = "open_console"
    const val ACTION_JOIN_QQ = "join_qq"
    const val ACTION_OPEN_URL = "open_url"

    private const val MAX_SECTIONS = 6
    private const val MAX_ITEMS_PER_SECTION = 16
    private const val MAX_LINKS = 6

    private val ALLOWED_FETCH_HOSTS = setOf(
        "zane-tv.github.io",
        "raw.githubusercontent.com",
        "gh-proxy.com",
        "ghfast.top",
    )

    private val ALLOWED_EXTERNAL_HOSTS = setOf(
        "github.com",
        "zane-tv.github.io",
    )

    val DEFAULT_GUIDE_VI: OpalGuideDocument = OpalGuideDocument(
        schemaVersion = 2,
        updatedAt = "2026-12-12",
        headline = "Hướng dẫn sử dụng ZDesk",
        subtitle = "Không cần Root · Bàn làm việc đa cửa sổ 120fps · Tài liệu trực tuyến",
        announcement = OpalGuideAnnouncement(
            badge = "Điểm mới",
            title = "Thanh tiêu đề siêu gọn, bố cục tự động và thu phóng theo ứng dụng",
            body = "Tự do kéo chỉnh kích thước cửa sổ trên mọi màn hình. Nhấn nút % trên thanh tiêu đề hoặc vào Cài đặt hiển thị để chỉnh tỷ lệ từng ứng dụng; một số ứng dụng cần tải lại để chuyển bố cục.",
        ),
        sections = listOf(
            OpalGuideSection(
                id = "features",
                title = "Tính năng cốt lõi",
                items = listOf(
                    OpalGuideItem(
                        badge = "120fps",
                        accent = "blue",
                        title = "Đa cửa sổ thực thụ & chia khung nhanh",
                        body = "Hỗ trợ kéo thả tự do, hút cạnh 8 hướng, chia nhanh 2–8 cửa sổ và lưu tối đa 5 hồ sơ bàn làm việc độc lập.",
                        action = ACTION_OPEN_TILING,
                        actionLabel = "Chia cửa sổ",
                    ),
                    OpalGuideItem(
                        badge = "Tức thì",
                        accent = "cyan",
                        title = "Bố cục tự động & tỷ lệ từng ứng dụng",
                        body = "Điều chỉnh mật độ hiển thị toàn cục hoặc chỉnh tỷ lệ phần trăm riêng từng ứng dụng, áp dụng ngay khi thả tay và tự động ghi nhớ.",
                        action = ACTION_OPEN_DPI,
                        actionLabel = "Chỉnh DPI",
                    ),
                    OpalGuideItem(
                        badge = "Phím chuột",
                        accent = "emerald",
                        title = "Bàn phím vật lý, bộ gõ & phím tắt",
                        body = "Tối ưu cho bàn phím Bluetooth/USB cùng hệ thống phím tắt bàn làm việc; dễ dàng xem bảng phím tắt, bật/tắt nhanh hoặc tắt riêng từng tổ hợp.",
                        action = ACTION_OPEN_SHORTCUTS,
                        actionLabel = "Phím tắt",
                    ),
                    OpalGuideItem(
                        badge = "Màn hình ngoài",
                        accent = "amber",
                        title = "Màn hình có dây & truyền hình không dây",
                        body = "Xuất hình tần số quét cao qua USB-C / HDMI hoặc Miracast lên TV, kèm bàn di chuột chính xác trên điện thoại và tắt màn hình tiết kiệm pin.",
                        action = ACTION_OPEN_CONTROL_CENTER,
                        actionLabel = "Điều khiển",
                    ),
                    OpalGuideItem(
                        badge = "Đa thiết bị",
                        accent = "blue",
                        title = "Truyền màn hình Mac / Windows / Web & tách âm thanh",
                        body = "Truyền toàn bộ bàn làm việc hoặc từng cửa sổ ứng dụng qua mạng nội bộ / USB, hỗ trợ tách âm thanh riêng giữa điện thoại và thiết bị nhận.",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "Bảng điều khiển",
                    ),
                    OpalGuideItem(
                        badge = "Tùy biến",
                        accent = "cyan",
                        title = "Tùy chỉnh thanh ứng dụng & ô bật nhanh",
                        body = "Ẩn/hiện thanh ứng dụng, tùy chỉnh vị trí, độ trong suốt và tỷ lệ biểu tượng; hỗ trợ thêm ô bật nhanh ZDesk trên thanh trạng thái hệ thống.",
                        action = ACTION_OPEN_DOCK_SETTINGS,
                        actionLabel = "Tùy chỉnh Dock",
                    ),
                ),
            ),
            OpalGuideSection(
                id = "tips",
                title = "Mẹo sử dụng & Khắc phục lỗi",
                items = listOf(
                    OpalGuideItem(
                        badge = "Phím tắt",
                        accent = "emerald",
                        title = "Chuyển ngôn ngữ gõ & xử lý trùng phím tắt",
                        body = "Với bàn phím vật lý, dùng Shift+Space, Ctrl+Space hoặc phím Địa cầu để đổi bộ gõ. Nếu Ctrl+W, Alt+Tab hay Esc trùng với trình duyệt hoặc trò chơi, hãy tắt riêng phím đó trong mục Phím tắt.",
                        action = ACTION_OPEN_SHORTCUTS,
                        actionLabel = "Cài đặt phím",
                    ),
                    OpalGuideItem(
                        badge = "Màn hình ngoài",
                        accent = "blue",
                        title = "Độ phân giải màn hình ngoài & chống cắt viền TV",
                        body = "Khi nối cáp USB-C / HDMI nên giữ chế độ Tự động để ưu tiên xuất độ phân giải gốc. Nếu TV bị cắt mép hình, hãy chỉnh lề an toàn 0–6% trong cài đặt hiển thị.",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "Cài đặt hiển thị",
                    ),
                    OpalGuideItem(
                        badge = "Cảm ứng",
                        accent = "amber",
                        title = "Xử lý khi cửa sổ không nhận chạm hoặc nhấp chuột",
                        body = "Hãy bật Gỡ lỗi USB (cùng cài đặt bảo mật liên quan trên HyperOS/ColorOS). Nếu hệ thống vẫn chặn điều khiển, vào Cài đặt → Cấu hình lõi và chuyển kênh nhập sang /dev/uhid.",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "Cấu hình lõi",
                    ),
                    OpalGuideItem(
                        badge = "Phản hồi",
                        accent = "cyan",
                        title = "Xuất nhật ký chẩn đoán & báo lỗi trên GitHub",
                        body = "Khi gặp sự cố hoặc muốn góp ý tính năng mới, hãy xuất nhật ký đã ẩn dữ liệu nhạy cảm trong mục Nhật ký và gửi báo cáo trực tiếp tại GitHub Issues của ZDesk.",
                        action = ACTION_OPEN_URL,
                        actionLabel = "Báo lỗi",
                        url = GITHUB_ISSUES_URL,
                    ),
                ),
            ),
        ),
        links = listOf(
            OpalGuideLink("Kho GitHub ZDesk", GITHUB_REPO_URL, ACTION_OPEN_URL),
            OpalGuideLink("Bản phát hành", GITHUB_RELEASES_URL, ACTION_OPEN_URL),
            OpalGuideLink("Báo lỗi / Góp ý", GITHUB_ISSUES_URL, ACTION_OPEN_URL),
        ),
    )

    val DEFAULT_GUIDE_EN: OpalGuideDocument = OpalGuideDocument(
        schemaVersion = 2,
        updatedAt = "2026-12-12",
        headline = "ZDesk User Guide",
        subtitle = "Root-Free · 120fps Multi-Window Workstation · Live Guide",
        announcement = OpalGuideAnnouncement(
            badge = "Highlights",
            title = "Ultra-Compact Title Bar, Auto Layout & Per-App Scaling",
            body = "Resize floating windows freely on any screen. Tap the % button in the title bar or open Display Settings to tune per-app scaling; reload an app if it needs to switch single/dual-pane layout.",
        ),
        sections = listOf(
            OpalGuideSection(
                id = "features",
                title = "Core Features",
                items = listOf(
                    OpalGuideItem(
                        badge = "120fps",
                        accent = "blue",
                        title = "True Multi-Window Desktop & Instant Tiling",
                        body = "Drag and resize freely with 8-way edge snapping, one-tap 2–8 window tiling layouts, and 5 persistent workspace profile slots.",
                        action = ACTION_OPEN_TILING,
                        actionLabel = "Tiling",
                    ),
                    OpalGuideItem(
                        badge = "Instant",
                        accent = "cyan",
                        title = "Auto Layout & Per-App Scaling",
                        body = "Adjust global workspace density or tune individual app zoom percentages in real time; changes apply immediately and persist per app.",
                        action = ACTION_OPEN_DPI,
                        actionLabel = "Display",
                    ),
                    OpalGuideItem(
                        badge = "Input",
                        accent = "emerald",
                        title = "Hardware Keyboard, IME & Shortcuts",
                        body = "Optimized for Bluetooth and USB keyboards with full desktop shortcuts; inspect, toggle globally, or disable individual hotkeys anytime.",
                        action = ACTION_OPEN_SHORTCUTS,
                        actionLabel = "Shortcuts",
                    ),
                    OpalGuideItem(
                        badge = "Monitors",
                        accent = "amber",
                        title = "Wired External Displays & Wireless TV Cast",
                        body = "High-refresh USB-C / HDMI monitor output and wireless Miracast TV projection, paired with a precision phone trackpad and screen-off power saving.",
                        action = ACTION_OPEN_CONTROL_CENTER,
                        actionLabel = "Control Center",
                    ),
                    OpalGuideItem(
                        badge = "Cross-Device",
                        accent = "blue",
                        title = "Mac / Windows / Web Cast & Split Audio",
                        body = "Cast the full desktop or standalone floating app windows over LAN or USB, with per-app audio split routing between phone and receiver.",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "Console",
                    ),
                    OpalGuideItem(
                        badge = "Custom",
                        accent = "cyan",
                        title = "Customizable Dock & Quick Settings Tiles",
                        body = "Hide or reposition the Dock, tune translucency and icon scale, and add Quick Settings tiles for instant desktop launch or screen-off.",
                        action = ACTION_OPEN_DOCK_SETTINGS,
                        actionLabel = "Dock Setup",
                    ),
                ),
            ),
            OpalGuideSection(
                id = "tips",
                title = "Tips & Troubleshooting",
                items = listOf(
                    OpalGuideItem(
                        badge = "Shortcuts",
                        accent = "emerald",
                        title = "Keyboard Language Switching & Hotkey Conflicts",
                        body = "Use Shift+Space, Ctrl+Space, or the Globe key on physical keyboards to switch IME languages. If Ctrl+W, Alt+Tab, or Esc clashes with browsers or games, disable that hotkey individually in Shortcuts.",
                        action = ACTION_OPEN_SHORTCUTS,
                        actionLabel = "Shortcuts",
                    ),
                    OpalGuideItem(
                        badge = "Displays",
                        accent = "blue",
                        title = "External Monitor Resolution & TV Overscan",
                        body = "Keep wired USB-C / HDMI displays on Auto mode for native resolution output. If a TV clips screen edges, adjust the 0–6% overscan margin in Display Settings.",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "Display",
                    ),
                    OpalGuideItem(
                        badge = "Touch",
                        accent = "amber",
                        title = "Fixing Unresponsive Touch or Clicks",
                        body = "Enable USB Debugging (plus security input options on HyperOS / ColorOS). If your ROM still blocks input injection, switch Input Backend to /dev/uhid under Settings → Engine.",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "Engine",
                    ),
                    OpalGuideItem(
                        badge = "Feedback",
                        accent = "cyan",
                        title = "Diagnostic Logs & GitHub Issues",
                        body = "For bug reports or feature ideas, export a sanitized diagnostic log from the Logs tab and open a ticket on the ZDesk GitHub Issues tracker.",
                        action = ACTION_OPEN_URL,
                        actionLabel = "Issues",
                        url = GITHUB_ISSUES_URL,
                    ),
                ),
            ),
        ),
        links = listOf(
            OpalGuideLink("GitHub Repo", GITHUB_REPO_URL, ACTION_OPEN_URL),
            OpalGuideLink("Releases", GITHUB_RELEASES_URL, ACTION_OPEN_URL),
            OpalGuideLink("Issues", GITHUB_ISSUES_URL, ACTION_OPEN_URL),
        ),
    )

    val DEFAULT_GUIDE_ZH: OpalGuideDocument = OpalGuideDocument(
        schemaVersion = 2,
        updatedAt = "2026-12-12",
        headline = "ZDesk 使用指南",
        subtitle = "免 Root · 120fps 多窗合成工作站 · 云端热更新文档",
        announcement = OpalGuideAnnouncement(
            badge = "窗口体验",
            title = "超紧凑标题栏、自动布局与单应用独立缩放",
            body = "自由调整窗口尺寸，无需手动切换手机或平板模式。通过标题栏百分比按钮或应用显示设置调整界面大小；部分应用需要重新加载才会切换单双栏布局。",
        ),
        sections = listOf(
            OpalGuideSection(
                id = "features",
                title = "核心特性",
                items = listOf(
                    OpalGuideItem(
                        badge = "120fps",
                        accent = "blue",
                        title = "真多窗桌面与一键分屏",
                        body = "支持自由拖拽缩放、边缘八向贴边、2~8 窗一键分屏排版与 5 套持久化桌面配置槽位。",
                        action = ACTION_OPEN_TILING,
                        actionLabel = "分屏布局",
                    ),
                    OpalGuideItem(
                        badge = "即时应用",
                        accent = "cyan",
                        title = "自动布局与应用独立缩放",
                        body = "支持调整全局显示密度，也可按百分比设置单个应用缩放比例，松手即生效并自动记忆配置。",
                        action = ACTION_OPEN_DPI,
                        actionLabel = "显示设置",
                    ),
                    OpalGuideItem(
                        badge = "键鼠优化",
                        accent = "emerald",
                        title = "物理键盘输入法与快捷键",
                        body = "连接蓝牙或 USB 实体键盘时支持系统候选栏与完整桌面快捷键；可随时查看、总开关关闭或单项禁用。",
                        action = ACTION_OPEN_SHORTCUTS,
                        actionLabel = "查看快捷键",
                    ),
                    OpalGuideItem(
                        badge = "外接大屏",
                        accent = "amber",
                        title = "有线显示器 & 无线电视投屏",
                        body = "支持 USB-C / HDMI 外接屏高刷输出与 Miracast 无线电视独立投射，搭配手机精准触控板与一键息屏省电。",
                        action = ACTION_OPEN_CONTROL_CENTER,
                        actionLabel = "控制中心",
                    ),
                    OpalGuideItem(
                        badge = "跨端协同",
                        accent = "blue",
                        title = "Mac / Windows / Web 投屏与音频分流",
                        body = "支持局域网与 USB 跨端投屏桌面或独立应用小窗，默认开启手机与桌面按应用独立音频分流。",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "打开控制台",
                    ),
                    OpalGuideItem(
                        badge = "个性化",
                        accent = "cyan",
                        title = "Dock 自定义与下拉快捷磁贴",
                        body = "支持隐藏底部 Dock、调节透明度与缩放比例；系统下拉控制中心支持添加「进入桌面 / 息屏 / 无线投屏」磁贴。",
                        action = ACTION_OPEN_DOCK_SETTINGS,
                        actionLabel = "自定义 Dock",
                    ),
                ),
            ),
            OpalGuideSection(
                id = "tips",
                title = "实用技巧与排障",
                items = listOf(
                    OpalGuideItem(
                        badge = "输入法",
                        accent = "emerald",
                        title = "物理键盘中英文切换与冲突处理",
                        body = "物理键盘模式下可用 Shift+Space、Ctrl+Space 或地球键切换中英文；若 Ctrl+W / Alt+Tab / Esc 与浏览器或游戏冲突，可在快捷键面板中单独关闭。",
                        action = ACTION_OPEN_SHORTCUTS,
                        actionLabel = "快捷键设置",
                    ),
                    OpalGuideItem(
                        badge = "外接屏",
                        accent = "blue",
                        title = "外接显示器分辨率与直投提示",
                        body = "有线 USB-C / HDMI 建议保持「自动（推荐）」模式以优先原生分辨率输出；电视画面被裁切时可在设置中调节 0–6% 安全边距。",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "显示设置",
                    ),
                    OpalGuideItem(
                        badge = "触控注入",
                        accent = "amber",
                        title = "如遇个别机型点击无响应",
                        body = "部分 ROM 限制系统输入注入时，可在主控制台「设置 → 引擎配置」中将输入后端切换为「/dev/uhid 内核通道」，恢复多点触控与键鼠响应。",
                        action = ACTION_OPEN_CONSOLE,
                        actionLabel = "引擎设置",
                    ),
                    OpalGuideItem(
                        badge = "问题反馈",
                        accent = "cyan",
                        title = "导出诊断日志与 GitHub 反馈",
                        body = "遇到偶发闪退或外接屏适配问题，可在主控制台「日志」页导出脱敏日志，并前往 ZDesk GitHub Issues 提交反馈与建议。",
                        action = ACTION_OPEN_URL,
                        actionLabel = "提交反馈",
                        url = GITHUB_ISSUES_URL,
                    ),
                ),
            ),
        ),
        links = listOf(
            OpalGuideLink("GitHub 仓库", GITHUB_REPO_URL, ACTION_OPEN_URL),
            OpalGuideLink("版本发布", GITHUB_RELEASES_URL, ACTION_OPEN_URL),
            OpalGuideLink("问题反馈", GITHUB_ISSUES_URL, ACTION_OPEN_URL),
        ),
    )

    val DEFAULT_GUIDE: OpalGuideDocument = DEFAULT_GUIDE_VI

    fun resolveGuideLocaleKey(locale: Locale = Locale.getDefault()): String {
        val lang = locale.language.lowercase(Locale.US)
        return when {
            lang == "vi" -> "vi"
            lang == "zh" -> "zh"
            else -> "en"
        }
    }

    fun defaultGuideForLocale(locale: Locale = Locale.getDefault()): OpalGuideDocument =
        when (resolveGuideLocaleKey(locale)) {
            "vi" -> DEFAULT_GUIDE_VI
            "zh" -> DEFAULT_GUIDE_ZH
            else -> DEFAULT_GUIDE_EN
        }

    fun buildFetchUrls(preferredRoute: AppUpdateLogic.DownloadRoute): List<String> {
        val proxy1 = AppUpdateLogic.DownloadRoute.PROXY_1.proxyPrefix + RAW_GITHUB_GUIDE_URL
        val proxy2 = AppUpdateLogic.DownloadRoute.PROXY_2.proxyPrefix + RAW_GITHUB_GUIDE_URL
        return when (preferredRoute) {
            AppUpdateLogic.DownloadRoute.PROXY_1 ->
                listOf(proxy1, proxy2, GITHUB_PAGES_GUIDE_URL, RAW_GITHUB_GUIDE_URL)
            AppUpdateLogic.DownloadRoute.PROXY_2 ->
                listOf(proxy2, proxy1, GITHUB_PAGES_GUIDE_URL, RAW_GITHUB_GUIDE_URL)
            AppUpdateLogic.DownloadRoute.DIRECT ->
                listOf(GITHUB_PAGES_GUIDE_URL, RAW_GITHUB_GUIDE_URL, proxy1, proxy2)
        }
    }

    fun isAllowedFetchUrl(url: String): Boolean {
        val uri = parseHttpsUri(url) ?: return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        return host in ALLOWED_FETCH_HOSTS
    }

    fun isAllowedExternalLinkUrl(url: String): Boolean {
        val uri = parseHttpsUri(url) ?: return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        return host in ALLOWED_EXTERNAL_HOSTS
    }

    fun formatSourceLabel(
        fromRemote: Boolean,
        updatedAt: String,
        refreshing: Boolean,
        locale: Locale = Locale.getDefault(),
    ): String = when (resolveGuideLocaleKey(locale)) {
        "vi" -> when {
            refreshing -> "Đang đồng bộ…"
            fromRemote && updatedAt.isNotBlank() -> "Trực tuyến · $updatedAt"
            fromRemote -> "Đã đồng bộ"
            else -> "Bản ngoại tuyến"
        }
        "zh" -> when {
            refreshing -> "同步云端…"
            fromRemote && updatedAt.isNotBlank() -> "云端最新 · $updatedAt"
            fromRemote -> "云端已同步"
            else -> "离线内置版"
        }
        else -> when {
            refreshing -> "Syncing…"
            fromRemote && updatedAt.isNotBlank() -> "Live · $updatedAt"
            fromRemote -> "Synced"
            else -> "Built-in offline"
        }
    }

    fun parseGuideJson(rawJson: String, locale: Locale = Locale.getDefault()): OpalGuideDocument? {
        if (rawJson.isBlank() || rawJson.length > 128_000) return null
        val root = try {
            AppUpdateLogic.JsonLite.parse(rawJson) as? Map<*, *>
        } catch (_: Throwable) {
            null
        } ?: return null

        val localeKey = resolveGuideLocaleKey(locale)
        val fallback = defaultGuideForLocale(locale)
        val localesMap = root["locales"] as? Map<*, *>
        val docMap: Map<*, *> = if (localesMap != null && localesMap.isNotEmpty()) {
            (localesMap[localeKey] as? Map<*, *>)
                ?: (localesMap["en"] as? Map<*, *>)
                ?: (localesMap["vi"] as? Map<*, *>)
                ?: (localesMap["zh"] as? Map<*, *>)
                ?: (localesMap.values.firstOrNull { it is Map<*, *> } as? Map<*, *>)
                ?: root
        } else {
            root
        }

        val isLocaleScoped = docMap !== root
        val schemaVersion = ((docMap["schemaVersion"] ?: root["schemaVersion"]) as? Number)?.toInt() ?: 1
        val headline = cleanText(
            if (isLocaleScoped) docMap["headline"] else root["headline"],
            80,
        ).ifEmpty { fallback.headline }
        val subtitle = cleanText(
            if (isLocaleScoped) docMap["subtitle"] else root["subtitle"],
            160,
        ).ifEmpty { fallback.subtitle }
        val updatedAt = cleanText(docMap["updatedAt"], 32).ifEmpty { cleanText(root["updatedAt"], 32) }

        val defaultAnnBadge = when (localeKey) {
            "vi" -> "Thông báo"
            "zh" -> "公告"
            else -> "Notice"
        }
        val annMap = (if (isLocaleScoped) docMap["announcement"] else root["announcement"]) as? Map<*, *>
        val announcement = if (annMap != null) {
            val aTitle = cleanText(annMap["title"], 120)
            val aBody = cleanText(annMap["body"], 440)
            if (aTitle.isNotEmpty() || aBody.isNotEmpty()) {
                OpalGuideAnnouncement(
                    badge = cleanText(annMap["badge"], 28).ifEmpty { defaultAnnBadge },
                    title = aTitle,
                    body = aBody,
                )
            } else {
                null
            }
        } else {
            null
        }

        val rawSections = (if (isLocaleScoped) docMap["sections"] else root["sections"]) as? List<*> ?: return null
        val sections = ArrayList<OpalGuideSection>()
        for (secAny in rawSections) {
            if (sections.size >= MAX_SECTIONS) break
            val secMap = secAny as? Map<*, *> ?: continue
            val secTitle = cleanText(secMap["title"], 48)
            val rawItems = secMap["items"] as? List<*> ?: continue
            val items = ArrayList<OpalGuideItem>()
            for (itemAny in rawItems) {
                if (items.size >= MAX_ITEMS_PER_SECTION) break
                val itemMap = itemAny as? Map<*, *> ?: continue
                val iTitle = cleanText(itemMap["title"], 96)
                val iBody = cleanText(itemMap["body"], 400)
                if (iTitle.isEmpty() || iBody.isEmpty()) continue
                var action = cleanText(itemMap["action"], 32)
                var actionLabel = cleanText(itemMap["actionLabel"], 28)
                var url = cleanText(itemMap["url"], 240)
                if (action == ACTION_OPEN_URL && !isAllowedExternalLinkUrl(url)) {
                    action = ""
                    actionLabel = ""
                    url = ""
                }
                items.add(
                    OpalGuideItem(
                        badge = cleanText(itemMap["badge"], 24),
                        accent = cleanText(itemMap["accent"], 16).lowercase(Locale.US),
                        title = iTitle,
                        body = iBody,
                        action = action,
                        actionLabel = actionLabel,
                        url = url,
                    ),
                )
            }
            if (secTitle.isNotEmpty() && items.isNotEmpty()) {
                val secId = cleanText(secMap["id"], 32).ifEmpty { "sec_${sections.size}" }
                sections.add(OpalGuideSection(id = secId, title = secTitle, items = items))
            }
        }
        if (sections.isEmpty()) return null

        val rawLinks = (if (isLocaleScoped) docMap["links"] else root["links"]) as? List<*>
        val links = ArrayList<OpalGuideLink>()
        if (rawLinks != null) {
            for (linkAny in rawLinks) {
                if (links.size >= MAX_LINKS) break
                val lm = linkAny as? Map<*, *> ?: continue
                val label = cleanText(lm["label"], 36)
                val action = cleanText(lm["action"], 32).ifEmpty { ACTION_OPEN_URL }
                val url = cleanText(lm["url"], 240)
                if (label.isEmpty()) continue
                if (action == ACTION_OPEN_URL && !isAllowedExternalLinkUrl(url)) continue
                links.add(OpalGuideLink(label = label, url = url, action = action))
            }
        }

        return OpalGuideDocument(
            schemaVersion = schemaVersion,
            updatedAt = updatedAt,
            headline = headline,
            subtitle = subtitle,
            announcement = announcement,
            sections = sections,
            links = links.ifEmpty { fallback.links },
        )
    }

    private fun parseHttpsUri(raw: String): URI? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return null
        }
        if (uri.rawUserInfo != null) return null
        return if ("https".equals(uri.scheme, ignoreCase = true)) uri else null
    }

    private fun cleanText(raw: Any?, maxLen: Int): String =
        (raw as? String)?.trim()?.take(maxLen).orEmpty()
}

/**
 * Runtime hot-update store for ZDesk's built-in multi-language Feature Guide.
 * Immediately renders cached/bundled content (0ms) and refreshes asynchronously in the background.
 */
object OpalGuideStore {
    private const val CACHE_FILENAME = "zdesk_guide_cache_v2.json"
    private const val LEGACY_CACHE_FILENAME = "opaldesk_guide_cache_v1.json"
    private const val REFRESH_TTL_MS = 30L * 60L * 1000L
    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 7_000

    private val ioExec = Executors.newSingleThreadExecutor { r ->
        Thread(r, "OpalGuideFetch").apply { isDaemon = true }
    }
    private val cacheHydrated = AtomicBoolean(false)
    private val legacyPurged = AtomicBoolean(false)
    private val refreshInFlight = AtomicBoolean(false)
    private val stateLock = Any()

    @Volatile
    private var lastSuccessFetchMs = 0L

    @Volatile
    private var activeLocale: Locale = Locale.getDefault()

    @Volatile
    private var cachedRawJson: String? = null

    private val _stateFlow = MutableStateFlow(OpalGuideUiState())
    val stateFlow: StateFlow<OpalGuideUiState> = _stateFlow.asStateFlow()

    fun syncLocale(ctx: Context?, locale: Locale) {
        ctx?.applicationContext?.let { appCtx ->
            scheduleLegacyCachePurge(appCtx)
            hydrateCache(appCtx)
        }
        synchronized(stateLock) {
            val prevKey = OpalGuidePolicy.resolveGuideLocaleKey(activeLocale)
            val nextKey = OpalGuidePolicy.resolveGuideLocaleKey(locale)
            activeLocale = locale
            val cur = _stateFlow.value
            val raw = cachedRawJson
            val nextDoc = if (cur.fromRemote && raw != null) {
                OpalGuidePolicy.parseGuideJson(raw, locale) ?: OpalGuidePolicy.defaultGuideForLocale(locale)
            } else {
                OpalGuidePolicy.defaultGuideForLocale(locale)
            }
            val nextErr = if (prevKey != nextKey) "" else cur.lastError
            if (nextDoc != cur.document || nextErr != cur.lastError) {
                _stateFlow.value = cur.copy(document = nextDoc, lastError = nextErr)
            }
        }
    }

    fun hydrateCache(ctx: Context?) {
        val appCtx = ctx?.applicationContext ?: return
        scheduleLegacyCachePurge(appCtx)
        if (!cacheHydrated.compareAndSet(false, true)) return
        ioExec.execute {
            purgeLegacyCache(appCtx)
            val file = File(appCtx.filesDir, CACHE_FILENAME)
            if (!file.isFile) return@execute
            val raw = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull() ?: return@execute
            val initialLocale = synchronized(stateLock) { activeLocale }
            val parsed = OpalGuidePolicy.parseGuideJson(raw, initialLocale) ?: return@execute
            synchronized(stateLock) {
                val cur = _stateFlow.value
                if (!cur.fromRemote) {
                    cachedRawJson = raw
                    val resolved = if (activeLocale == initialLocale) {
                        parsed
                    } else {
                        OpalGuidePolicy.parseGuideJson(raw, activeLocale) ?: parsed
                    }
                    _stateFlow.value = cur.copy(document = resolved, fromRemote = true)
                }
            }
        }
    }

    fun refreshIfStale(ctx: Context?, force: Boolean = false, locale: Locale? = null) {
        val appCtx = ctx?.applicationContext ?: return
        val targetLocale = locale ?: resolveContextLocale(ctx)
        syncLocale(appCtx, targetLocale)
        val now = System.currentTimeMillis()
        if (!force && lastSuccessFetchMs > 0L && (now - lastSuccessFetchMs) < REFRESH_TTL_MS) {
            return
        }
        if (!refreshInFlight.compareAndSet(false, true)) return
        synchronized(stateLock) {
            _stateFlow.value = _stateFlow.value.copy(refreshing = true, lastError = "")
        }

        ioExec.execute {
            try {
                purgeLegacyCache(appCtx)
                val route = AppUpdateLogic.DownloadRoute.fromIndex(AppPrefs.getUpdateDownloadRoute(appCtx))
                val candidates = OpalGuidePolicy.buildFetchUrls(route)
                var fetchedRaw: String? = null
                var fetchedDoc: OpalGuideDocument? = null
                var lastErr = ""

                for (urlStr in candidates) {
                    if (!OpalGuidePolicy.isAllowedFetchUrl(urlStr)) continue
                    val attempt = fetchUrlText(urlStr)
                    if (attempt.isSuccess) {
                        val raw = attempt.getOrNull().orEmpty()
                        val fetchLocale = synchronized(stateLock) { activeLocale }
                        val parsed = OpalGuidePolicy.parseGuideJson(raw, fetchLocale)
                        if (parsed != null) {
                            fetchedRaw = raw
                            fetchedDoc = parsed
                            break
                        } else {
                            lastErr = "Invalid guide JSON format"
                        }
                    } else {
                        lastErr = attempt.exceptionOrNull()?.message ?: "Network timeout"
                    }
                }

                if (fetchedDoc != null && fetchedRaw != null) {
                    lastSuccessFetchMs = System.currentTimeMillis()
                    runCatching {
                        val tmp = File(appCtx.filesDir, "$CACHE_FILENAME.tmp")
                        val dst = File(appCtx.filesDir, CACHE_FILENAME)
                        tmp.writeText(fetchedRaw, StandardCharsets.UTF_8)
                        if (!tmp.renameTo(dst)) {
                            dst.writeText(fetchedRaw, StandardCharsets.UTF_8)
                            tmp.delete()
                        }
                    }
                    val resolvedDoc = synchronized(stateLock) {
                        cachedRawJson = fetchedRaw
                        val doc = OpalGuidePolicy.parseGuideJson(fetchedRaw, activeLocale) ?: fetchedDoc
                        _stateFlow.value = OpalGuideUiState(
                            document = doc,
                            fromRemote = true,
                            refreshing = false,
                            lastError = "",
                        )
                        doc
                    }
                    OpalLogStore.i("Guide", "Synced remote guide (updatedAt=${resolvedDoc.updatedAt})")
                } else {
                    synchronized(stateLock) {
                        _stateFlow.value = _stateFlow.value.copy(
                            refreshing = false,
                            lastError = if (force) localizedOfflineError(activeLocale) else "",
                        )
                    }
                    if (force && lastErr.isNotBlank()) {
                        OpalLogStore.w("Guide", "Remote guide refresh failed: $lastErr")
                    }
                }
            } finally {
                refreshInFlight.set(false)
            }
        }
    }

    private fun scheduleLegacyCachePurge(appCtx: Context) {
        if (!legacyPurged.compareAndSet(false, true)) return
        ioExec.execute { purgeLegacyCache(appCtx) }
    }

    private fun purgeLegacyCache(appCtx: Context) {
        runCatching {
            val legacy = File(appCtx.filesDir, LEGACY_CACHE_FILENAME)
            if (legacy.exists()) legacy.delete()
        }
    }

    private fun resolveContextLocale(ctx: Context?): Locale {
        val explicitPref = runCatching {
            ctx?.let { OpalLocalePolicy.normalizeLanguagePref(AppPrefs.getLanguagePref(it)) }
        }.getOrNull()
        if (explicitPref != null && explicitPref != OpalLocalePolicy.LANG_SYSTEM) {
            return OpalLocalePolicy.toLocale(explicitPref)
        }
        val loc = runCatching {
            ctx?.resources?.configuration?.locales?.takeIf { !it.isEmpty }?.get(0)
        }.getOrNull()
        return loc ?: synchronized(stateLock) { activeLocale }
    }

    private fun localizedOfflineError(locale: Locale): String =
        when (OpalGuidePolicy.resolveGuideLocaleKey(locale)) {
            "vi" -> "Không thể kết nối hướng dẫn trực tuyến (đang hiển thị bản ngoại tuyến)"
            "zh" -> "暂未连上云端指南（当前展示离线版）"
            else -> "Unable to reach live guide (showing offline copy)"
        }

    private fun fetchUrlText(urlStr: String): Result<String> = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ZDesk-Android")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            if (!OpalGuidePolicy.isAllowedFetchUrl(conn.url.toString())) {
                throw SecurityException("Disallowed redirect host")
            }
            val maxBytes = 128_000
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(4096)
            conn.inputStream.use { input ->
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IllegalStateException("Guide payload too large")
                    }
                    out.write(buf, 0, read)
                }
            }
            out.toString(StandardCharsets.UTF_8.name())
        } finally {
            conn.disconnect()
        }
    }
}
