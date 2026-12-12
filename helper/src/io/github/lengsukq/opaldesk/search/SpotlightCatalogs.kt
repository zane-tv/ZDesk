package io.github.lengsukq.opaldesk.search

import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.ui.ConsoleSectionKeys

private fun t(vi: String, en: String): String = OpalLocalePolicy.pick(vi = vi, en = en)

/**
 * Pure JVM live state snapshot used by [ConsoleSearchCatalog] to display dynamic status badges
 * and contextual subtitles inside Host Console & DeX Spotlight search results.
 */
data class ConsoleSpotlightState(
    val connected: Boolean = false,
    val rootEnhanced: Boolean = false,
    val windowCount: Int = 0,
    val remoteConnected: Boolean = false,
    val lanShareActive: Boolean = false,
    val lanEndpoint: String = "",
    val extDisplaySummary: String = "",
    val themeModeLabel: String = t("Sáng", "Light"),
    val targetFpsLabel: String = t("Tự động", "Auto"),
    val uiScaleLabel: String = "125%",
    val resolutionSummary: String = t("Tự thích ứng EDID", "Adaptive EDID"),
    val perAppDpiSummary: String = t("Tự động", "Auto"),
    val peripheralsSummary: String = "1.45×",
    val imeSummary: String = t("Tự động thông minh", "Smart Auto"),
    val shortcutsSummary: String = t("Đã bật 12 phím", "12 enabled"),
    val notifAccessGranted: Boolean = false,
    val callControlEnabled: Boolean = false,
    val bleNearbyEnabled: Boolean = false,
    val slotSummary: String = t("Hồ sơ 1", "Slot 1"),
    val audioSummary: String = t("Tách luồng", "Split Audio"),
    val usbTetherEnabled: Boolean = false,
    val inputBackendSummary: String = t("Tự động · Hạn mức 6", "Auto · Quota 6"),
    val currentVersion: String = "1.0.22",
    val availableReleaseTag: String? = null,
    val hostScreenOff: Boolean = false,
    val trustedPeerCount: Int = 0,
)

/**
 * Pure JVM live state snapshot used by [DexCommandCatalog] inside DeX Desktop Spotlight.
 */
data class DexSpotlightState(
    val openWindowCount: Int = 0,
    val hasFocusedWindow: Boolean = false,
    val isExternalMonitor: Boolean = false,
    val isDarkTheme: Boolean = false,
    val dockVisible: Boolean = true,
    val topBarVisible: Boolean = false,
    val hostScreenOff: Boolean = false,
    val canControlPhoneTrackpad: Boolean = false,
    val phoneTrackpadVisible: Boolean = false,
    val resolutionEditable: Boolean = false,
    val unreadNotificationCount: Int = 0,
)

object ConsoleSpotlightActionIds {
    const val ENTER_DEX = "console_action_enter_dex"
    const val OPEN_TRACKPAD = "console_action_open_trackpad"
    const val OPEN_ACTIVATION = "console_action_open_activation"
    const val TOGGLE_WIFI_SHARE = "console_action_toggle_wifi_share"
    const val CHECK_UPDATE = "console_action_check_update"
    const val OPEN_GUIDE = "console_action_open_guide"
    const val PICK_WALLPAPER = "console_action_pick_wallpaper"
    const val REPORT_ISSUE = "console_action_report_issue"
    const val TOGGLE_SCREEN_OFF = "console_action_toggle_screen_off"
    const val COMPLETE_EXIT = "console_action_complete_exit"
}

object DexCommandIds {
    const val SPLIT_2 = "dex_cmd_split_2"
    const val SPLIT_2_MAIN_SIDE = "dex_cmd_split_2_main_side"
    const val SPLIT_3 = "dex_cmd_split_3"
    const val SPLIT_4_COLS = "dex_cmd_split_4_cols"
    const val SPLIT_4_GRID = "dex_cmd_split_4_grid"
    const val SPLIT_6_GRID = "dex_cmd_split_6_grid"
    const val CASCADE = "dex_cmd_cascade"
    const val EXPOSE = "dex_cmd_expose"
    const val MINIMIZE_ALL = "dex_cmd_minimize_all"
    const val CLOSE_ALL = "dex_cmd_close_all"
    const val SCREENSHOT_WINDOW = "dex_cmd_screenshot_window"
    const val SCREENSHOT_DESKTOP = "dex_cmd_screenshot_desktop"
    const val TOGGLE_BLACKOUT = "dex_cmd_toggle_blackout"
    const val TOGGLE_TRACKPAD = "dex_cmd_toggle_trackpad"
    const val OPEN_DPI = "dex_cmd_open_dpi"
    const val OPEN_RESOLUTION = "dex_cmd_open_resolution"
    const val OPEN_IME = "dex_cmd_open_ime"
    const val OPEN_SHORTCUTS = "dex_cmd_open_shortcuts"
    const val PICK_WALLPAPER = "dex_cmd_pick_wallpaper"
    const val TOGGLE_THEME = "dex_cmd_toggle_theme"
    const val TOGGLE_DOCK = "dex_cmd_toggle_dock"
    const val TOGGLE_TOP_BAR = "dex_cmd_toggle_top_bar"
    const val OPEN_GUIDE = "dex_cmd_open_guide"
    const val OPEN_NOTIFICATIONS = "dex_cmd_open_notifications"
    const val OPEN_CONTROL_CENTER = "dex_cmd_open_control_center"
    const val OPEN_CONSOLE = "dex_cmd_open_console"
    const val EXIT_DEX = "dex_cmd_exit_dex"
}

/**
 * Single Source of Truth catalog of all Host Console instant actions (10) and settings/section
 * deep-links (27 across Tabs 0..4) with bilingual English/Vietnamese copy and search keywords.
 */
object ConsoleSearchCatalog {

    val QUICK_CHIPS: List<Pair<String, String>>
        get() = listOf(
            t("Độ phân giải", "Resolution") to t("độ phân giải", "resolution"),
            t("DPI / Cỡ chữ", "DPI / Font") to "dpi",
            t("Bộ gõ / IME", "IME / Input") to "ime",
            t("Truyền hình", "Cast") to "cast",
            t("Cảm ứng UHID", "UHID Touch") to "uhid",
            t("Phím tắt", "Shortcuts") to "shortcut",
            t("Thông báo", "Alerts") to "notification",
            t("Nhật ký", "Logs") to "log",
        )

    fun buildItems(liveState: ConsoleSpotlightState = ConsoleSpotlightState()): List<SpotlightItem> =
        buildActionItems(liveState) + buildSectionItems(liveState)

    fun buildActionItems(liveState: ConsoleSpotlightState = ConsoleSpotlightState()): List<SpotlightItem> = listOf(
        SpotlightItem(
            id = ConsoleSpotlightActionIds.ENTER_DEX,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = t("Mở Bàn làm việc trên máy", "Enter Local Desktop"),
            subtitle = if (liveState.windowCount > 0) {
                t(
                    "Đang chạy (${liveState.windowCount} cửa sổ) · Quay lại Bàn làm việc ngay",
                    "Workstation active (${liveState.windowCount} windows) · Return to desktop now",
                )
            } else {
                t(
                    "Mở ngay không gian đa cửa sổ toàn màn hình trên điện thoại",
                    "Launch the full-screen multi-window desktop workstation on this device",
                )
            },
            badge = if (liveState.connected) t("Bàn làm việc", "Workstation") else t("Cần kích hoạt", "Activate"),
            keywords = listOf(
                "dex", "desktop", "workstation", "multiwindow", "enter desktop", "launch",
                "bàn làm việc", "ban lam viec", "đa cửa sổ", "da cua so", "vào bàn làm việc", "vao ban lam viec",
            ),
            pinyinInitials = "blv,dex,wk,ed",
            pinned = true,
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.OPEN_TRACKPAD,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = t("Mở Bàn di chuột điện thoại", "Open Phone Trackpad"),
            subtitle = t(
                "Biến màn hình điện thoại thành bàn di chuột đa điểm cho màn rời hoặc thiết bị nhận",
                "Use the phone screen as a precision multi-touch trackpad for external or cast displays",
            ),
            badge = t("Màn rời / Truyền", "External / Cast"),
            keywords = listOf(
                "trackpad", "touchpad", "mousepad", "remote", "cursor",
                "bàn di chuột", "ban di chuot", "di chuột", "di chuot", "điều khiển", "dieu khien",
            ),
            pinyinInitials = "bdc,tp,mbdc",
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.OPEN_ACTIVATION,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = if (liveState.connected) {
                t("Kích hoạt lại nhân đa cửa sổ", "Reactivate Window Engine")
            } else {
                t("Kích hoạt nhân đa cửa sổ", "Activate Window Engine")
            },
            subtitle = t(
                "Khởi chạy tiến trình nền bằng Gỡ lỗi không dây, Shizuku, PC ADB hoặc Root tùy chọn",
                "Start the background daemon via Wireless Debugging, Shizuku, PC ADB, or optional Root",
            ),
            badge = when {
                liveState.connected && liveState.rootEnhanced -> t("Root sẵn sàng", "Root Ready")
                liveState.connected -> t("Nhân sẵn sàng", "Engine Ready")
                else -> t("Chưa kích hoạt", "Inactive")
            },
            keywords = listOf(
                "adb", "shizuku", "root", "daemon", "activate", "engine", "wireless debugging", "reconnect",
                "kích hoạt", "kich hoat", "gỡ lỗi không dây", "go loi khong day", "nhân", "nhan", "cấp quyền", "cap quyen",
            ),
            pinyinInitials = "kh,khn,adb,szk",
            pinned = !liveState.connected,
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.TOGGLE_WIFI_SHARE,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = if (liveState.lanShareActive) {
                t("Tắt truyền không dây qua mạng cục bộ", "Stop Wireless LAN Share")
            } else {
                t("Bật truyền không dây qua mạng cục bộ", "Start Wireless LAN Share")
            },
            subtitle = if (liveState.lanShareActive && liveState.lanEndpoint.isNotEmpty()) {
                t(
                    "Đang phát · ${liveState.lanEndpoint} (chạm để dừng chia sẻ mạng nội bộ)",
                    "Active · ${liveState.lanEndpoint} (tap to stop LAN sharing)",
                )
            } else {
                t(
                    "Bật/tắt chia sẻ TLS không dây nội bộ, truyền tới PC, máy tính bảng hoặc trình duyệt không cần PIN",
                    "Toggle TLS LAN sharing to cast to Mac, Windows, tablet, or browser with no PIN",
                )
            },
            badge = if (liveState.lanShareActive) t("Đang bật", "On") else t("Đang tắt", "Off"),
            keywords = listOf(
                "wifi", "lan", "cast", "share", "wireless", "mac", "web", "pc", "stream",
                "truyền không dây", "truyen khong day", "chia sẻ", "chia se", "mạng nội bộ", "mang noi bo", "truyền màn hình", "truyen man hinh",
            ),
            pinyinInitials = "tkd,wls,lan,cast",
            pinned = true,
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.CHECK_UPDATE,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = t("Kiểm tra cập nhật ứng dụng", "Check for App Updates"),
            subtitle = t(
                "Bản hiện tại v${liveState.currentVersion} · Kiểm tra bản phát hành mới trên GitHub Releases",
                "Current v${liveState.currentVersion} · Check GitHub Releases for new versions",
            ),
            badge = liveState.availableReleaseTag ?: "v${liveState.currentVersion}",
            keywords = listOf(
                "update", "release", "github", "upgrade", "version", "new version",
                "cập nhật", "cap nhat", "nâng cấp", "nang cap", "phiên bản", "phien ban",
            ),
            pinyinInitials = "cn,ktcn,upd",
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.OPEN_GUIDE,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = t("Mở Hướng dẫn & Mẹo sử dụng", "Open User Guide & Tips"),
            subtitle = t(
                "Xem tổng quan tính năng, phím tắt, sổ tay khắc phục sự cố và thông báo mới",
                "Browse feature highlights, keyboard shortcuts, troubleshooting docs, and announcements",
            ),
            badge = t("Hướng dẫn", "Guide"),
            keywords = listOf(
                "guide", "help", "docs", "tutorial", "manual", "faq",
                "hướng dẫn", "huong dan", "trợ giúp", "tro giup", "mẹo", "meo", "tài liệu", "tai lieu",
            ),
            pinyinInitials = "hd,hdsd,gd",
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.PICK_WALLPAPER,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = t("Đổi hình nền Bàn làm việc từ thư viện", "Change Desktop Wallpaper from Gallery"),
            subtitle = t(
                "Chọn ảnh trên máy làm hình nền cho Bàn làm việc và nền hiệu ứng Bảng điều khiển",
                "Pick a local photo for the desktop background and console ambient backdrop",
            ),
            badge = t("Hình nền", "Wallpaper"),
            keywords = listOf(
                "wallpaper", "photo", "background", "gallery", "image",
                "hình nền", "hinh nen", "ảnh nền", "anh nen", "thư viện ảnh", "thu vien anh", "đổi hình nền", "doi hinh nen",
            ),
            pinyinInitials = "hn,dhn,wp",
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.REPORT_ISSUE,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = t("Báo lỗi & Xuất nhật ký chẩn đoán", "Report Issue & Diagnostic Logs"),
            subtitle = t(
                "Mở trang Nhật ký để gửi báo lỗi, đề xuất tính năng hoặc xuất báo cáo đầy đủ",
                "Open Diagnostics & Logs to file bug reports, request features, or export logs",
            ),
            badge = t("Nhật ký", "Logs"),
            keywords = listOf(
                "bug", "issue", "report", "feedback", "log", "github", "diagnostic", "crash",
                "báo lỗi", "bao loi", "phản hồi", "phan hoi", "nhật ký", "nhat ky", "chẩn đoán", "chan doan",
            ),
            pinyinInitials = "bl,nk,cd,rpt",
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.TOGGLE_SCREEN_OFF,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = if (liveState.hostScreenOff) {
                t("Bật lại màn hình điện thoại", "Wake Phone Screen")
            } else {
                t("Tắt màn hình điện thoại tiết kiệm pin", "Turn Off Phone Screen (Power Save)")
            },
            subtitle = t(
                "Tắt tấm nền OLED trên điện thoại khi xuất màn rời hoặc truyền hình (chạm đúp hoặc bấm nút nguồn để bật lại)",
                "Power off the phone OLED panel while casting or using an external display (double-tap or press Power to wake)",
            ),
            badge = if (liveState.hostScreenOff) t("Đang tắt", "Screen Off") else t("Đang sáng", "Screen On"),
            keywords = listOf(
                "blackout", "screen off", "oled", "power", "battery", "wake", "dim",
                "tắt màn hình", "tat man hinh", "tiết kiệm pin", "tiet kiem pin", "chống lưu ảnh", "chong luu anh", "bật màn hình", "bat man hinh",
            ),
            pinyinInitials = "tmh,so,blk",
        ),
        SpotlightItem(
            id = ConsoleSpotlightActionIds.COMPLETE_EXIT,
            category = SpotlightCategory.CONSOLE_ACTION,
            title = t("Thoát hoàn toàn ZDesk", "Quit ZDesk Completely"),
            subtitle = t(
                "Lưu hồ sơ hiện tại, dừng tiến trình nền đa cửa sổ và dịch vụ rồi thoát hẳn",
                "Save the current profile, stop the multi-window daemon and services, and exit cleanly",
            ),
            badge = t("Thoát", "Quit"),
            keywords = listOf(
                "exit", "quit", "stop", "kill", "shutdown", "zdesk",
                "thoát", "thoat", "đóng hẳn", "dong han", "dừng dịch vụ", "dung dich vu",
            ),
            pinyinInitials = "tht,qt,ex",
        ),
    )

    fun buildSectionItems(liveState: ConsoleSpotlightState = ConsoleSpotlightState()): List<SpotlightItem> = listOf(
        // === Tab 0: Workstation ===
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.HERO}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Trạng thái Bàn làm việc & Phiên chạy", "Workstation Dashboard & Session Status"),
            subtitle = t(
                "Xem trạng thái kết nối nhân, số cửa sổ đang mở, vào Bàn làm việc hoặc ngắt phiên truyền",
                "View engine status, active window count, enter desktop, or disconnect active casts",
            ),
            badge = t("Bàn làm việc", "Workstation"),
            keywords = listOf(
                "home", "dashboard", "hero", "status", "session", "windows", "workstation",
                "trang chủ", "trang chu", "bàn làm việc", "ban lam viec", "trạng thái", "trang thai", "cửa sổ", "cua so",
            ),
            pinyinInitials = "ttblv,dash,home",
            tabIndex = 0,
            sectionKey = ConsoleSectionKeys.HERO,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.QUICK_TILES}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Ô thao tác nhanh Màn rời & Truyền không dây", "External Cast & Wireless Share Quick Tiles"),
            subtitle = t(
                "Vào nhanh xuất màn hình USB-C / TV hoặc bật tắt truyền không dây nội bộ",
                "Quick entry for USB-C / TV casting and one-tap wireless LAN sharing",
            ),
            badge = t("Bàn làm việc", "Workstation"),
            keywords = listOf(
                "tile", "bento", "quick", "cards", "external", "share", "toggle",
                "thao tác nhanh", "thao tac nhanh", "màn rời", "man roi", "truyền nhanh", "truyen nhanh",
            ),
            pinyinInitials = "ttn,qt,bento",
            tabIndex = 0,
            sectionKey = ConsoleSectionKeys.QUICK_TILES,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.INTERCONNECT}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Kết nối liên thiết bị (Kết nối / Phát máy này / Truyền TV)", "Cross-Device Interconnect (Connect / Share / TV)"),
            subtitle = if (liveState.lanShareActive) {
                t(
                    "Đang bật truyền không dây · Tìm thiết bị cùng mạng, cửa sổ độc lập và TV Miracast",
                    "Wireless share active · LAN discovery, floating app windows, and TV Miracast",
                )
            } else {
                t(
                    "Kết nối PC/máy tính bảng/điện thoại, bật phát màn hình hoặc quét mã truyền trình duyệt",
                    "Connect to Mac/PC/tablet/phone, enable sharing, or scan QR for Web Cast",
                )
            },
            badge = if (liveState.lanShareActive) t("Đang phát", "Sharing") else t("Bàn làm việc", "Workstation"),
            keywords = listOf(
                "interconnect", "cast", "peer", "mirror", "miracast", "web", "qr", "tv", "streaming", "floating app",
                "kết nối", "ket noi", "liên thiết bị", "lien thiet bi", "truyền màn hình", "truyen man hinh",
                "phát máy này", "phat may nay", "quét mã", "quet ma", "truyền tv", "truyen tv",
            ),
            pinyinInitials = "knltb,ic,cast,qr",
            tabIndex = 0,
            sectionKey = ConsoleSectionKeys.INTERCONNECT,
            pinned = true,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.MANUAL_CONNECT}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Kết nối thủ công qua địa chỉ IP", "Manual IP Address Cast Connection"),
            subtitle = t(
                "Nhập trực tiếp IP:Cổng để truyền màn hình hoặc ứng dụng khi khác lớp mạng hoặc chưa tự tìm thấy",
                "Enter IP:Port directly when across subnets or when automatic discovery is unavailable",
            ),
            badge = t("Bàn làm việc", "Workstation"),
            keywords = listOf(
                "ip", "port", "manual", "host", "19878", "direct", "subnet",
                "thủ công", "thu cong", "địa chỉ ip", "dia chi ip", "cổng", "cong", "kết nối trực tiếp", "ket noi truc tiep",
            ),
            pinyinInitials = "kntc,ip,mip",
            tabIndex = 0,
            sectionKey = ConsoleSectionKeys.MANUAL_CONNECT,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.TRUSTED_PEERS}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Quản lý thiết bị tin cậy vĩnh viễn", "Trusted Peer Devices"),
            subtitle = t(
                "Xem hoặc thu hồi quyền kết nối trực tiếp không cần xác nhận của máy tính và máy tính bảng",
                "View or revoke permanently authorized computers and tablets for instant PIN-free casting",
            ),
            badge = if (liveState.trustedPeerCount > 0) {
                t("${liveState.trustedPeerCount} thiết bị", "${liveState.trustedPeerCount} paired")
            } else {
                t("Bàn làm việc", "Workstation")
            },
            keywords = listOf(
                "trust", "trusted", "pair", "revoke", "auth", "peer", "devices",
                "tin cậy", "tin cay", "thiết bị đã ghép", "thiet bi da ghep", "thu hồi", "thu hoi", "ủy quyền", "uy quyen",
            ),
            pinyinInitials = "tbtc,tp,tr",
            tabIndex = 0,
            sectionKey = ConsoleSectionKeys.TRUSTED_PEERS,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.SLOTS_QUICK}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Chuyển nhanh Hồ sơ cấu hình", "Quick Workspace Slot Switcher"),
            subtitle = t(
                "Chuyển nhanh giữa 5 hồ sơ cấu hình cho máy, màn hình rời hoặc thiết bị nhận truyền hình",
                "Switch between profiles 1–5 for local, external monitor, or cast workstation setups",
            ),
            badge = liveState.slotSummary,
            keywords = listOf(
                "slot", "slots", "profile", "preset", "workspace", "switch", "layout",
                "hồ sơ", "ho so", "cấu hình", "cau hinh", "chuyển nhanh", "chuyen nhanh", "khe cấu hình", "khe cau hinh",
            ),
            pinyinInitials = "hs,cnhs,slot",
            tabIndex = 0,
            sectionKey = ConsoleSectionKeys.SLOTS_QUICK,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.DEVICE_SPECS}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Thông số & Cấu hình máy", "Device Specifications"),
            subtitle = t(
                "Xem kiểu máy, chip xử lý, RAM, bộ nhớ trong, pin, nhiệt độ và IP cục bộ theo thời gian thực",
                "View device model, processor, live RAM, storage usage, battery temperature, and local IP",
            ),
            badge = t("Phần cứng", "Hardware"),
            keywords = listOf(
                "specs", "spec", "hardware", "device info", "ram", "memory", "storage", "cpu", "soc", "chip", "battery", "temp", "temperature", "android version", "abi",
                "thông số", "thong so", "cấu hình máy", "cau hinh may", "phần cứng", "phan cung", "bộ nhớ", "bo nho", "vi xử lý", "vi xu ly", "nhiệt độ", "nhiet do",
            ),
            pinyinInitials = "tsm,chm,ram,cpu",
            tabIndex = 0,
            sectionKey = ConsoleSectionKeys.DEVICE_SPECS,
        ),

        // === Tab 1: Display & Peripherals ===
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.APPEARANCE}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Giao diện Kính lỏng (Sáng / Hệ thống / Tối)", "Liquid Glass Appearance (Light / System / Dark)"),
            subtitle = t(
                "Chuyển phong cách Kính sáng trong trẻo hoặc Kính tối cho Bảng điều khiển và Bàn làm việc",
                "Switch between Light Glass, System, and Dark Glass styling across Console and Desktop",
            ),
            badge = liveState.themeModeLabel,
            keywords = listOf(
                "theme", "dark", "light", "appearance", "glass", "night", "mode",
                "giao diện", "giao dien", "chủ đề", "chu de", "kính sáng", "kinh sang", "kính tối", "kinh toi", "nền tối", "nen toi",
            ),
            pinyinInitials = "gd,kl,th",
            tabIndex = 1,
            sectionKey = ConsoleSectionKeys.APPEARANCE,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.FPS_DPI}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Tần số quét, Tỉ lệ giao diện & Siêu lấy mẫu", "Refresh Rate, UI Scale & Supersampling"),
            subtitle = t(
                "Đặt mục tiêu 60/90/120Hz, tỉ lệ giao diện TV 100%–200%, siêu lấy mẫu tiết kiệm pin và tự tắt màn hình",
                "Configure 60/90/120Hz target FPS, 100%–200% TV UI scale, power-saving supersampling, and auto screen-off",
            ),
            badge = "${liveState.targetFpsLabel} · ${liveState.uiScaleLabel}",
            keywords = listOf(
                "fps", "hz", "120", "90", "60", "scale", "dpi", "supersample", "refresh rate", "font size", "large font", "small font", "power",
                "tần số quét", "tan so quet", "khung hình", "khung hinh", "tỉ lệ", "ti le", "phóng to", "phong to", "cỡ chữ", "co chu",
                "chữ to", "chu to", "chữ nhỏ", "chu nho", "siêu lấy mẫu", "sieu lay mau", "tắt màn hình", "tat man hinh",
            ),
            pinyinInitials = "tsq,fps,hz,tl",
            tabIndex = 1,
            sectionKey = ConsoleSectionKeys.FPS_DPI,
            pinned = true,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.EXTERNAL_DISPLAY}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Màn hình rời & Truyền TV không dây", "External Monitor & Wireless TV Cast"),
            subtitle = liveState.extDisplaySummary.ifBlank {
                t(
                    "Tự tràn viền, Bàn di chuột điện thoại, chế độ Presentation và vùng an toàn chống cắt viền TV",
                    "Auto full-screen, Phone Trackpad, Presentation mode, and TV overscan safe margins",
                )
            },
            badge = if (liveState.extDisplaySummary.isNotBlank()) t("Đã kết nối", "Connected") else t("Hiển thị", "Display"),
            keywords = listOf(
                "hdmi", "typec", "usb-c", "dp", "tv", "miracast", "overscan", "presentation", "ar", "glasses", "monitor", "external display",
                "màn hình rời", "man hinh roi", "màn hình ngoài", "man hinh ngoai", "tivi", "truyền tv", "truyen tv",
                "cắt viền", "cat vien", "viền đen", "vien den", "vùng an toàn", "vung an toan", "bàn di chuột", "ban di chuot",
            ),
            pinyinInitials = "mhr,hdmi,tv,ed",
            tabIndex = 1,
            sectionKey = ConsoleSectionKeys.EXTERNAL_DISPLAY,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.CUSTOM_RESOLUTION}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Độ phân giải & Tần số quét tùy chỉnh", "Custom Resolution & Refresh Rate"),
            subtitle = t(
                "Chuyển chế độ gốc EDID, mẫu 2K/4K/1080p/21:9 hoặc tự nhập Rộng × Cao × Hz",
                "Switch between native EDID, 2K/4K/1080p/21:9 presets, or custom Width × Height × Hz",
            ),
            badge = liveState.resolutionSummary,
            keywords = listOf(
                "resolution", "4k", "2k", "1080p", "720p", "21:9", "edid", "hz", "120", "60", "ultrawide", "aspect ratio", "refresh rate",
                "độ phân giải", "do phan giai", "tần số quét", "tan so quet", "tỉ lệ màn hình", "ti le man hinh", "tùy chỉnh", "tuy chinh",
            ),
            pinyinInitials = "dpg,res,4k,2k,fbl",
            tabIndex = 1,
            sectionKey = ConsoleSectionKeys.CUSTOM_RESOLUTION,
            pinned = true,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.PER_APP_DPI}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("DPI riêng theo ứng dụng & DPI toàn cục", "Per-App DPI & Global DPI"),
            subtitle = t(
                "Chỉnh riêng cỡ chữ và mật độ hiển thị cho từng ứng dụng khi chữ quá to hoặc quá nhỏ",
                "Customize font and interface density per app to fix oversized or tiny UI",
            ),
            badge = liveState.perAppDpiSummary,
            keywords = listOf(
                "dpi", "density", "font", "size", "per-app", "large font", "small font", "zoom", "scaling",
                "mật độ", "mat do", "cỡ chữ", "co chu", "chữ to", "chu to", "chữ nhỏ", "chu nho", "từng ứng dụng", "tung ung dung",
            ),
            pinyinInitials = "dpi,pad,cc",
            tabIndex = 1,
            sectionKey = ConsoleSectionKeys.PER_APP_DPI,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.PERIPHERALS_WALLPAPER}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Chuột phím ngoài, Tốc độ con trỏ & Hình nền", "External Mouse/Keyboard, Pointer Speed & Wallpaper"),
            subtitle = t(
                "Chọn đích định tuyến chuột phím Bluetooth/USB, chỉnh độ nhạy con trỏ và hình nền Bàn làm việc",
                "Configure Bluetooth/USB mouse & keyboard routing, pointer sensitivity, and desktop wallpaper",
            ),
            badge = liveState.peripheralsSummary,
            keywords = listOf(
                "mouse", "keyboard", "bluetooth", "pointer", "cursor", "sensitivity", "wallpaper", "speed", "peripherals",
                "chuột", "chuot", "bàn phím", "ban phim", "con trỏ", "con tro", "độ nhạy", "do nhay", "hình nền", "hinh nen", "ngoại vi", "ngoai vi",
            ),
            pinyinInitials = "cpn,ct,hn,ms",
            tabIndex = 1,
            sectionKey = ConsoleSectionKeys.PERIPHERALS_WALLPAPER,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.KEYBOARD_SHORTCUTS}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Phím tắt bàn phím rời", "External Keyboard Shortcuts"),
            subtitle = t(
                "Quản lý Alt+Space/Ctrl+K tìm nhanh, Alt+Tab chuyển cửa sổ, chia màn hình và công tắc chuyển tiếp",
                "Manage Alt+Space/Ctrl+K search, Alt+Tab switching, window tiling, and key passthrough",
            ),
            badge = liveState.shortcutsSummary,
            keywords = listOf(
                "shortcut", "shortcuts", "hotkey", "keymap", "alt+tab", "ctrl+w", "ctrl+k", "alt+space", "keyboard",
                "phím tắt", "phim tat", "tổ hợp phím", "to hop phim", "bàn phím rời", "ban phim roi",
            ),
            pinyinInitials = "pt,kb,hk",
            tabIndex = 1,
            sectionKey = ConsoleSectionKeys.KEYBOARD_SHORTCUTS,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.DEX_IME}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Bộ gõ Bàn làm việc & Khóa bàn phím", "Desktop IME & Keyboard Lock"),
            subtitle = t(
                "Cài khóa bộ gõ trong Bàn làm việc, nhập liệu trực tiếp khi truyền và quy tắc bàn phím ảo",
                "Configure Desktop IME lock, silent cast text channel, and on-screen keyboard policy",
            ),
            badge = liveState.imeSummary,
            keywords = listOf(
                "ime", "input", "keyboard", "gboard", "typing", "candidate", "soft keyboard", "vietnamese", "telex", "vni",
                "bộ gõ", "bo go", "nhập liệu", "nhap lieu", "gõ chữ", "go chu", "bàn phím ảo", "ban phim ao", "khóa bộ gõ", "khoa bo go",
            ),
            pinyinInitials = "bg,ime,srf,nl",
            tabIndex = 1,
            sectionKey = ConsoleSectionKeys.DEX_IME,
            pinned = true,
        ),

        // === Tab 2: System Settings ===
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.NOTIFICATIONS_COMPANION}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Thông báo đồng bộ, Cuộc gọi & Điểm phát Bluetooth", "Synced Alerts, Call Control & BLE Hotspot"),
            subtitle = t(
                "Thông báo ${if (liveState.notifAccessGranted) "đã cấp quyền" else "chưa cấp quyền"} · Cuộc gọi ${if (liveState.callControlEnabled) "đang bật" else "đang tắt"} · Bluetooth gần ${if (liveState.bleNearbyEnabled) "đang bật" else "đang tắt"}",
                "Alerts ${if (liveState.notifAccessGranted) "granted" else "pending"} · Call control ${if (liveState.callControlEnabled) "on" else "off"} · BLE nearby ${if (liveState.bleNearbyEnabled) "on" else "off"}",
            ),
            badge = when {
                liveState.callControlEnabled && liveState.bleNearbyEnabled -> t("Đang bật · Gọi/BLE", "On · Call/BLE")
                liveState.callControlEnabled -> t("Đang bật · Cuộc gọi", "On · Call")
                liveState.bleNearbyEnabled -> t("Đang bật · Bluetooth", "On · BLE")
                liveState.notifAccessGranted -> t("Đang bật", "On")
                else -> t("Đang tắt", "Off")
            },
            keywords = listOf(
                "notification", "notifications", "sms", "otp", "code", "call", "phone", "dial", "ble", "bluetooth", "nearby", "hotspot", "companion", "sync",
                "thông báo", "thong bao", "tin nhắn", "tin nhan", "mã xác nhận", "ma xac nhan", "mã otp", "ma otp",
                "cuộc gọi", "cuoc goi", "điện thoại", "dien thoai", "nghe gọi", "nghe goi", "điểm phát", "diem phat", "đồng bộ", "dong bo",
            ),
            pinyinInitials = "tb,cg,ble,otp",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.NOTIFICATIONS_COMPANION,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.STARTUP_APPS}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Hành vi khởi động & Danh sách ứng dụng", "Startup Behavior & App List"),
            subtitle = t(
                "Tự vào Bàn làm việc khi mở ứng dụng, sắp xếp theo tần suất mở và biểu tượng Hướng dẫn",
                "Auto-enter Desktop on app launch, sort apps by frequency, and toggle desktop Guide icon",
            ),
            badge = t("Cài đặt", "Settings"),
            keywords = listOf(
                "startup", "launch", "auto", "sort", "drawer", "app list", "guide icon",
                "khởi động", "khoi dong", "tự động vào", "tu dong vao", "danh sách ứng dụng", "danh sach ung dung", "sắp xếp", "sap xep",
            ),
            pinyinInitials = "kd,dsud,st",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.STARTUP_APPS,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.APP_UPDATE_GUIDE}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Cập nhật ứng dụng & Hướng dẫn sử dụng", "App Updates & User Guide"),
            subtitle = t(
                "Tự động kiểm tra bản mới trên GitHub, cập nhật thủ công và mở hướng dẫn tích hợp",
                "Auto-check GitHub releases, manually update, and open the built-in user guide",
            ),
            badge = liveState.availableReleaseTag ?: "v${liveState.currentVersion}",
            keywords = listOf(
                "update", "version", "guide", "release", "github", "upgrade",
                "cập nhật", "cap nhat", "phiên bản", "phien ban", "hướng dẫn", "huong dan",
            ),
            pinyinInitials = "cn,hd,upd",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.APP_UPDATE_GUIDE,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.SLOTS_AUTO_LAYOUT}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Hồ sơ cấu hình & Tự khôi phục bố cục", "Workspace Slots & Auto Layout Restore"),
            subtitle = t(
                "Quản lý 5 hồ sơ bối cảnh, đổi tên, tự khớp theo thiết bị và khôi phục vị trí cửa sổ khi vào Bàn làm việc",
                "Manage 5 workspace profiles, rename slots, auto-match displays, and restore window layouts on enter",
            ),
            badge = liveState.slotSummary,
            keywords = listOf(
                "slot", "slots", "layout", "restore", "profile", "memory", "auto layout", "rename",
                "hồ sơ", "ho so", "bố cục", "bo cuc", "tự khôi phục", "tu khoi phuc", "ghi nhớ cửa sổ", "ghi nho cua so", "đổi tên", "doi ten",
            ),
            pinyinInitials = "hsbc,kp,slot",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.SLOTS_AUTO_LAYOUT,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.AUDIO_MEDIA}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Tách âm thanh & Micro / Camera từ xa", "Split Audio & Remote Mic / Camera"),
            subtitle = t(
                "Phát âm thanh riêng giữa điện thoại và Bàn làm việc theo từng ứng dụng, truyền micro và camera ảo Root",
                "Route app audio separately between phone and desktop, stream remote mic, and enable Root virtual camera",
            ),
            badge = liveState.audioSummary,
            keywords = listOf(
                "audio", "sound", "mic", "microphone", "camera", "media", "split", "speaker", "video call",
                "âm thanh", "am thanh", "tách âm", "tach am", "loa", "micro", "máy ảnh", "may anh", "gọi video", "goi video",
            ),
            pinyinInitials = "at,tat,mic,cam",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.AUDIO_MEDIA,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.USB_TETHER_BETA}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Truyền qua USB Tethering thử nghiệm (Beta)", "Experimental USB Tethering Cast (Beta)"),
            subtitle = t(
                "Kết nối trực tiếp qua cáp USB không cần ADB với kênh lắng nghe cách ly thử nghiệm",
                "ADB-free wired USB tethering cast with an isolated experimental listener channel",
            ),
            badge = if (liveState.usbTetherEnabled) t("Beta · Đang bật", "Beta · On") else "Beta",
            keywords = listOf(
                "usb", "tether", "tethering", "rndis", "beta", "hotspot", "wired", "cable",
                "chia sẻ mạng usb", "chia se mang usb", "cáp usb", "cap usb", "có dây", "co day", "thử nghiệm", "thu nghiem",
            ),
            pinyinInitials = "usb,utb,rndis",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.USB_TETHER_BETA,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.ENGINE_LOWLEVEL}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Nhân hệ thống: Định tuyến cảm ứng & Hạn mức màn ảo", "Engine Low-Level: Input Routing & Virtual Display Quota"),
            subtitle = t(
                "Chuyển IInputManager / Linux /dev/uhid khắc phục lỗi không bấm được và chỉnh số màn ảo chạy đồng thời",
                "Switch IInputManager / Linux /dev/uhid to fix blocked touches and tune concurrent virtual display quota",
            ),
            badge = liveState.inputBackendSummary,
            keywords = listOf(
                "uhid", "input", "touch", "cant click", "unresponsive", "miui", "hyperos", "xiaomi", "vd", "quota", "pool", "hibernate", "lowlevel",
                "cảm ứng", "cam ung", "không bấm được", "khong bam duoc", "liệt cảm ứng", "liet cam ung",
                "màn ảo", "man ao", "hạn mức", "han muc", "ngủ đông", "ngu dong", "nhân hệ thống", "nhan he thong",
            ),
            pinyinInitials = "uhid,nht,ma,hm",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.ENGINE_LOWLEVEL,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.LANGUAGE}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Ngôn ngữ ứng dụng", "App Language"),
            subtitle = t(
                "Theo hệ thống hoặc chọn riêng Tiếng Việt / Tiếng Anh cho ZDesk",
                "Follow system or pick English / Vietnamese specifically for ZDesk",
            ),
            badge = t("Hệ thống", "System"),
            keywords = listOf(
                "language", "locale", "english", "vietnamese", "system", "tiếng việt", "tieng viet",
                "ngôn ngữ", "ngon ngu", "tiếng anh", "tieng anh", "hệ thống", "he thong",
            ),
            pinyinInitials = "nn,lang,en,vi",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.LANGUAGE,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.AUTOMATION}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Tự động hóa MCP", "MCP Automation"),
            subtitle = t(
                "Quản lý dịch vụ tự động hóa cục bộ, quyền truy cập và thông tin kết nối",
                "Manage local automation server, permissions, and connection details",
            ),
            badge = t("Hệ thống", "System"),
            keywords = listOf(
                "mcp", "automation", "developer", "debug", "api", "agent",
                "tự động hóa", "tu dong hoa", "lập trình", "lap trinh", "gỡ lỗi", "go loi",
            ),
            pinyinInitials = "mcp,tdh,auto",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.AUTOMATION,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.MAINTENANCE}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Bảo trì phiên & Gỡ cài đặt", "Session Maintenance & Uninstall"),
            subtitle = t(
                "Đóng toàn bộ cửa sổ, dừng nhân đa cửa sổ hoặc chuẩn bị gỡ cài đặt ZDesk",
                "Close all windows, stop the engine, or prepare to uninstall ZDesk",
            ),
            badge = t("Hệ thống", "System"),
            keywords = listOf(
                "maintenance", "uninstall", "stop engine", "close all windows", "cleanup", "reset",
                "bảo trì", "bao tri", "gỡ cài đặt", "go cai dat", "dừng nhân", "dung nhan", "đóng hết cửa sổ", "dong het cua so", "dọn dẹp", "don dep",
            ),
            pinyinInitials = "bt,gcd,dn,mnt",
            tabIndex = 2,
            sectionKey = ConsoleSectionKeys.MAINTENANCE,
        ),

        // === Tab 3: Diagnostics & Logs ===
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.DIAGNOSTICS_LOGS}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Nhật ký chẩn đoán, Báo lỗi & Cộng đồng GitHub", "Diagnostic Logs, Issue Reports & GitHub Community"),
            subtitle = t(
                "Xem nhật ký trực tiếp của ứng dụng & tiến trình nền, sao chép báo cáo, báo lỗi hoặc mở GitHub",
                "Inspect live client & daemon logs, export reports, file bug reports, or visit GitHub Issues",
            ),
            badge = t("Nhật ký", "Logs"),
            keywords = listOf(
                "log", "logs", "debug", "diagnostic", "report", "bug", "github", "issues", "export", "crash",
                "nhật ký", "nhat ky", "chẩn đoán", "chan doan", "báo lỗi", "bao loi", "phản hồi", "phan hoi", "xuất báo cáo", "xuat bao cao",
            ),
            pinyinInitials = "nkcd,log,bug,gh",
            tabIndex = 3,
            sectionKey = ConsoleSectionKeys.DIAGNOSTICS_LOGS,
        ),
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.FEEDBACK_TRACKING}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Theo dõi phản hồi & Tiến độ sửa lỗi", "Feedback Tracking & Fix Status"),
            subtitle = t(
                "Tra cứu trả lời từ nhà phát triển, trạng thái sửa lỗi và phiên bản cập nhật theo mã phản hồi 8 ký tự",
                "Look up developer replies, fix progress, and target releases with your 8-character ticket code",
            ),
            badge = t("Phản hồi", "Feedback"),
            keywords = listOf(
                "feedback", "track", "status", "code", "reply", "fix", "ticket",
                "theo dõi", "theo doi", "phản hồi", "phan hoi", "tiến độ", "tien do", "mã phản hồi", "ma phan hoi", "sửa lỗi", "sua loi",
            ),
            pinyinInitials = "tdph,fb,trk",
            tabIndex = 3,
            sectionKey = ConsoleSectionKeys.FEEDBACK_TRACKING,
        ),

        // === Tab 4: Plugins ===
        SpotlightItem(
            id = "section_${ConsoleSectionKeys.PLUGINS}",
            category = SpotlightCategory.CONSOLE_SECTION,
            title = t("Trung tâm tiện ích mở rộng", "Plugin Center"),
            subtitle = t(
                "Cài đặt, cập nhật, gỡ tiện ích và cấu hình Moonlight, IPv6, DDNS",
                "Install, update, and remove plugins plus configure Moonlight, IPv6, and DDNS",
            ),
            badge = t("Tiện ích", "Plugins"),
            keywords = listOf(
                "plugin", "plugins", "moonlight", "ipv6", "ddns", "extensions", "stream", "remote",
                "tiện ích", "tien ich", "mở rộng", "mo rong", "điều khiển từ xa", "dieu khien tu xa",
            ),
            pinyinInitials = "ti,ttti,plg",
            tabIndex = 4,
            sectionKey = ConsoleSectionKeys.PLUGINS,
        ),
    )
}

/**
 * Single Source of Truth catalog of DeX Desktop instant commands surfaced inside DeX Spotlight
 * alongside running windows, installed apps, and Host Console deep-links.
 */
object DexCommandCatalog {

    val QUICK_CHIPS: List<Pair<String, String>>
        get() = listOf(
            t("Chia màn", "Split") to "split",
            t("Chụp ảnh", "Capture") to "screenshot",
            "DPI" to "dpi",
            t("Tổng quan", "Exposé") to "expose",
            t("Tắt màn", "Screen Off") to "screen off",
            t("Bộ gõ", "IME") to "ime",
            t("Giao diện", "Theme") to "theme",
            t("Điều khiển", "Console") to "console",
        )

    fun buildItems(liveState: DexSpotlightState = DexSpotlightState()): List<SpotlightItem> = listOf(
        SpotlightItem(
            id = DexCommandIds.SPLIT_2,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Chia đôi Trái / Phải (2 cột)", "Split Left / Right (2 Columns)"),
            subtitle = t(
                "Tự động xếp các cửa sổ đang hiện thành 2 cột bằng nhau",
                "Tile visible windows evenly into two side-by-side columns",
            ),
            badge = "Alt+2",
            keywords = listOf(
                "split", "tile", "2", "columns", "side by side", "layout",
                "chia đôi", "chia doi", "chia màn hình", "chia man hinh", "2 cột", "2 cot", "xếp cửa sổ", "xep cua so",
            ),
            pinyinInitials = "cd,sp2,cmh",
            pinned = true,
        ),
        SpotlightItem(
            id = DexCommandIds.SPLIT_2_MAIN_SIDE,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Chia Chính / Phụ (64 / 36)", "Main & Side Split (64 / 36)"),
            subtitle = t(
                "Cửa sổ chính lớn bên trái kết hợp cửa sổ phụ gọn bên phải",
                "Large primary window on the left paired with a sidebar window on the right",
            ),
            badge = t("Bố cục", "Layout"),
            keywords = listOf(
                "split", "main", "side", "sidebar", "64/36", "tile",
                "chính phụ", "chinh phu", "chia màn hình", "chia man hinh", "cột phụ", "cot phu",
            ),
            pinyinInitials = "cp,ms,sp",
        ),
        SpotlightItem(
            id = DexCommandIds.SPLIT_3,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Chia 3 cột song song", "3-Column Split"),
            subtitle = t(
                "Xếp các cửa sổ đang hiện thành 3 cột bằng nhau theo chiều ngang",
                "Arrange visible windows into three equal vertical columns",
            ),
            badge = "Alt+3",
            keywords = listOf(
                "split", "3", "three", "columns", "tile",
                "3 cột", "3 cot", "chia ba", "chia 3", "chia màn hình", "chia man hinh",
            ),
            pinyinInitials = "c3c,sp3",
        ),
        SpotlightItem(
            id = DexCommandIds.SPLIT_4_COLS,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Chia 4 cột song song", "4-Column Split"),
            subtitle = t(
                "Phù hợp màn hình siêu rộng 21:9 hoặc 4K xếp 4 cửa sổ cạnh nhau",
                "Ideal for ultrawide or 4K monitors with four windows side by side",
            ),
            badge = "Alt+4",
            keywords = listOf(
                "split", "4", "four", "columns", "ultrawide", "tile",
                "4 cột", "4 cot", "chia bốn", "chia bon", "màn hình siêu rộng", "man hinh sieu rong",
            ),
            pinyinInitials = "c4c,sp4",
        ),
        SpotlightItem(
            id = DexCommandIds.SPLIT_4_GRID,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Chia lưới 2×2 (4 ô)", "2×2 Grid Split (4 Windows)"),
            subtitle = t(
                "Xếp 4 cửa sổ thành lưới 2×2 để làm việc đa nhiệm hiệu quả",
                "Tile four windows in a crisp 2×2 grid for multitasking",
            ),
            badge = "Alt+G",
            keywords = listOf(
                "split", "grid", "4", "2x2", "quad", "tile",
                "lưới 2x2", "luoi 2x2", "4 ô", "4 o", "chia lưới", "chia luoi",
            ),
            pinyinInitials = "cl4,g22,sp4g",
            pinned = true,
        ),
        SpotlightItem(
            id = DexCommandIds.SPLIT_6_GRID,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Chia lưới 3×2 (6 ô)", "3×2 Grid Split (6 Windows)"),
            subtitle = t(
                "Xếp 6 cửa sổ theo lưới 3×2 dành cho màn hình lớn nhiều tác vụ",
                "Tile six windows in a 3×2 grid for large-screen multitasking",
            ),
            badge = "Alt+6",
            keywords = listOf(
                "split", "grid", "6", "3x2", "six", "tile",
                "lưới 3x2", "luoi 3x2", "6 ô", "6 o", "chia lưới", "chia luoi",
            ),
            pinyinInitials = "cl6,g32,sp6",
        ),
        SpotlightItem(
            id = DexCommandIds.CASCADE,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Xếp chồng bậc thang cửa sổ", "Cascade Windows"),
            subtitle = t(
                "Xếp gọn các cửa sổ hiện có theo kiểu bậc thang cổ điển",
                "Arrange open windows in a classic staggered cascade",
            ),
            badge = t("Bố cục", "Layout"),
            keywords = listOf(
                "cascade", "stack", "stagger", "arrange", "organize",
                "xếp chồng", "xep chong", "bậc thang", "bac thang", "sắp xếp cửa sổ", "sap xep cua so",
            ),
            pinyinInitials = "xc,bt,csc",
        ),
        SpotlightItem(
            id = DexCommandIds.EXPOSE,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Tổng quan đa cửa sổ (Exposé)", "Window Overview (Exposé)"),
            subtitle = t(
                "Xem thu nhỏ toàn bộ ${liveState.openWindowCount} cửa sổ đang mở để chuyển nhanh",
                "Preview thumbnails of all ${liveState.openWindowCount} open windows and switch instantly",
            ),
            badge = t("${liveState.openWindowCount} cửa sổ", "${liveState.openWindowCount} win"),
            keywords = listOf(
                "expose", "mission control", "overview", "multitask", "switcher", "windows",
                "tổng quan", "tong quan", "đa nhiệm", "da nhiem", "chuyển cửa sổ", "chuyen cua so",
            ),
            pinyinInitials = "tq,exp,mc",
            pinned = true,
        ),
        SpotlightItem(
            id = DexCommandIds.MINIMIZE_ALL,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Thu nhỏ tất cả / Hiện màn hình chính", "Minimize All / Show Desktop"),
            subtitle = t(
                "Thu gọn ngay mọi cửa sổ đang mở để lộ màn hình chính thoáng sạch",
                "Minimize every visible app window in one step to reveal the clean desktop",
            ),
            badge = t("Màn chính", "Desktop"),
            keywords = listOf(
                "minimize", "desktop", "hide", "show desktop", "clear screen",
                "thu nhỏ tất cả", "thu nho tat ca", "hiện màn hình chính", "hien man hinh chinh", "ẩn cửa sổ", "an cua so",
            ),
            pinyinInitials = "tntc,hmhc,min",
        ),
        SpotlightItem(
            id = DexCommandIds.CLOSE_ALL,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Đóng tất cả cửa sổ ứng dụng", "Close All App Windows"),
            subtitle = t(
                "Đóng toàn bộ ứng dụng đang mở trên Bàn làm việc và giải phóng màn ảo",
                "Close every open app window on the desktop and free virtual displays",
            ),
            badge = t("Dọn sạch", "Clear"),
            keywords = listOf(
                "close all", "clear", "kill", "free", "windows",
                "đóng tất cả", "dong tat ca", "đóng hết", "dong het", "dọn cửa sổ", "don cua so", "giải phóng", "giai phong",
            ),
            pinyinInitials = "dtc,cls",
        ),
        SpotlightItem(
            id = DexCommandIds.SCREENSHOT_WINDOW,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Chụp cửa sổ đang chọn", "Capture Focused Window"),
            subtitle = t(
                "Chụp sắc nét cửa sổ đang tiêu điểm, lưu thư viện và sao chép vào bộ nhớ tạm",
                "Capture the focused window in full resolution, save to Gallery, and copy to clipboard",
            ),
            badge = if (liveState.hasFocusedWindow) t("Cửa sổ chọn", "Focused") else t("Chưa chọn", "None"),
            keywords = listOf(
                "screenshot", "capture", "snap", "window", "clipboard",
                "chụp màn hình", "chup man hinh", "chụp cửa sổ", "chup cua so", "chụp ảnh", "chup anh",
            ),
            pinyinInitials = "ccs,ssw,cap",
            pinned = true,
        ),
        SpotlightItem(
            id = DexCommandIds.SCREENSHOT_DESKTOP,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Chụp toàn bộ Bàn làm việc", "Capture Full Desktop"),
            subtitle = t(
                "Chụp toàn màn hình Bàn làm việc hiện tại và lưu vào thư mục Ảnh",
                "Capture the entire desktop screen and save it to your Gallery",
            ),
            badge = t("Toàn màn", "Full Screen"),
            keywords = listOf(
                "screenshot", "full", "desktop", "capture", "screen",
                "chụp toàn màn hình", "chup toan man hinh", "chụp bàn làm việc", "chup ban lam viec", "chụp ảnh", "chup anh",
            ),
            pinyinInitials = "ctm,ssd,fcap",
        ),
        SpotlightItem(
            id = DexCommandIds.TOGGLE_BLACKOUT,
            category = SpotlightCategory.DEX_ACTION,
            title = if (liveState.hostScreenOff) {
                t("Bật lại màn hình điện thoại", "Wake Phone Screen")
            } else {
                t("Tắt màn hình điện thoại tiết kiệm pin", "Turn Off Phone Screen (Power Save)")
            },
            subtitle = t(
                "Tắt màn hình điện thoại khi xuất màn rời hoặc truyền hình để giảm nóng, chạm đúp để bật lại",
                "Turn off the phone panel while casting or using an external display; double-tap anytime to wake",
            ),
            badge = if (liveState.hostScreenOff) t("Đang tắt", "Screen Off") else t("Đang sáng", "Screen On"),
            keywords = listOf(
                "blackout", "screen off", "sleep", "oled", "power", "wake",
                "tắt màn hình", "tat man hinh", "tiết kiệm pin", "tiet kiem pin", "bật màn hình", "bat man hinh",
            ),
            pinyinInitials = "tmh,so,blk",
        ),
        SpotlightItem(
            id = DexCommandIds.TOGGLE_TRACKPAD,
            category = SpotlightCategory.DEX_ACTION,
            title = if (liveState.phoneTrackpadVisible) {
                t("Đóng Bàn di chuột điện thoại", "Close Phone Trackpad")
            } else {
                t("Mở Bàn di chuột điện thoại", "Open Phone Trackpad")
            },
            subtitle = if (liveState.canControlPhoneTrackpad) {
                t(
                    "Biến màn hình điện thoại thành bàn di chuột đa điểm khi xuất màn hình rời",
                    "Turn the phone screen into a multi-touch trackpad in external display mode",
                )
            } else {
                t(
                    "Khả dụng khi kết nối màn hình rời hoặc đang truyền Bàn làm việc",
                    "Available while connected to an external monitor or casting the desktop",
                )
            },
            badge = if (liveState.phoneTrackpadVisible) t("Đang mở", "Open") else t("Bàn di chuột", "Trackpad"),
            keywords = listOf(
                "trackpad", "touchpad", "phone", "mouse", "remote",
                "bàn di chuột", "ban di chuot", "di chuột", "di chuot",
            ),
            pinyinInitials = "bdc,tp",
        ),
        SpotlightItem(
            id = DexCommandIds.OPEN_DPI,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Bảng chỉnh DPI trực tiếp", "Live DPI Adjuster"),
            subtitle = t(
                "Kéo chỉnh DPI toàn cục và tỉ lệ chữ riêng từng ứng dụng với xem trước trực tiếp",
                "Drag to adjust global DPI and per-app font scaling with live window preview",
            ),
            badge = t("Xem trước", "Live Preview"),
            keywords = listOf(
                "dpi", "scale", "font", "zoom", "density", "size",
                "cỡ chữ", "co chu", "tỉ lệ", "ti le", "mật độ", "mat do", "phóng to", "phong to",
            ),
            pinyinInitials = "dpi,cdpi,cc",
            pinned = true,
        ),
        SpotlightItem(
            id = DexCommandIds.OPEN_RESOLUTION,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Độ phân giải & Tần số quét tùy chỉnh", "Custom Resolution & Refresh Rate"),
            subtitle = if (liveState.resolutionEditable) {
                t(
                    "Mở bảng đổi EDID, 2K/4K hoặc tự nhập kích thước và tần số quét",
                    "Open the resolution sheet to switch EDID, 2K/4K, or custom dimensions & Hz",
                )
            } else {
                t(
                    "Hỗ trợ đổi độ phân giải và tần số quét khi đang dùng màn rời hoặc truyền màn hình",
                    "Switch output resolution and refresh rate live during external display or cast sessions",
                )
            },
            badge = t("Độ phân giải", "Resolution"),
            keywords = listOf(
                "resolution", "4k", "2k", "1080p", "120", "hz", "edid", "refresh rate",
                "độ phân giải", "do phan giai", "tần số quét", "tan so quet",
            ),
            pinyinInitials = "dpg,res,4k,2k",
        ),
        SpotlightItem(
            id = DexCommandIds.OPEN_IME,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Cài đặt Bộ gõ & Bàn phím", "Desktop IME & Keyboard Settings"),
            subtitle = t(
                "Chỉnh nhập liệu trực tiếp khi truyền, quy tắc bàn phím rời và khóa bộ gõ",
                "Configure silent cast input, hardware keyboard policy, and IME locking",
            ),
            badge = t("Bộ gõ", "IME"),
            keywords = listOf(
                "ime", "input", "keyboard", "gboard", "typing", "soft keyboard",
                "bộ gõ", "bo go", "nhập liệu", "nhap lieu", "bàn phím", "ban phim",
            ),
            pinyinInitials = "bg,ime,bp",
        ),
        SpotlightItem(
            id = DexCommandIds.OPEN_SHORTCUTS,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Tra cứu & Bật/tắt Phím tắt bàn phím", "Keyboard Shortcuts Cheat Sheet & Toggles"),
            subtitle = t(
                "Xem toàn bộ phím tắt bàn phím rời và tắt riêng từng phím dễ xung đột",
                "Browse all hardware keyboard shortcuts and disable conflicting bindings individually",
            ),
            badge = t("Phím tắt", "Shortcuts"),
            keywords = listOf(
                "shortcuts", "hotkey", "keymap", "keyboard", "cheatsheet",
                "phím tắt", "phim tat", "tra cứu phím tắt", "tra cuu phim tat", "tổ hợp phím", "to hop phim",
            ),
            pinyinInitials = "pt,hk,ks",
        ),
        SpotlightItem(
            id = DexCommandIds.PICK_WALLPAPER,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Đổi hình nền Bàn làm việc", "Change Desktop Wallpaper"),
            subtitle = t(
                "Chọn ảnh từ thư viện hệ thống để đặt làm hình nền Bàn làm việc ngay",
                "Pick an image from your gallery to apply immediately as the desktop wallpaper",
            ),
            badge = t("Hình nền", "Wallpaper"),
            keywords = listOf(
                "wallpaper", "background", "photo", "gallery",
                "hình nền", "hinh nen", "đổi hình nền", "doi hinh nen", "ảnh nền", "anh nen",
            ),
            pinyinInitials = "hn,dhn,wp",
        ),
        SpotlightItem(
            id = DexCommandIds.TOGGLE_THEME,
            category = SpotlightCategory.DEX_ACTION,
            title = if (liveState.isDarkTheme) {
                t("Chuyển sang Kính sáng", "Switch to Light Glass")
            } else {
                t("Chuyển sang Kính tối", "Switch to Dark Glass")
            },
            subtitle = t(
                "Đổi nhanh giữa giao diện Kính sáng và Kính tối trên Bàn làm việc",
                "Toggle immediately between Light Glass and Dark Glass desktop themes",
            ),
            badge = if (liveState.isDarkTheme) t("Đang tối", "Dark") else t("Đang sáng", "Light"),
            keywords = listOf(
                "theme", "dark", "light", "appearance", "glass", "night",
                "giao diện", "giao dien", "chủ đề", "chu de", "kính sáng", "kinh sang", "kính tối", "kinh toi", "tối", "toi", "sáng", "sang",
            ),
            pinyinInitials = "gd,ks,kt,th",
        ),
        SpotlightItem(
            id = DexCommandIds.TOGGLE_DOCK,
            category = SpotlightCategory.DEX_ACTION,
            title = if (liveState.dockVisible) {
                t("Ẩn Thanh ứng dụng (Dock)", "Hide Dock")
            } else {
                t("Hiện Thanh ứng dụng (Dock)", "Show Dock")
            },
            subtitle = t(
                "Bật hoặc ẩn thanh Dock để mở rộng tối đa không gian làm việc",
                "Toggle Dock visibility to maximize vertical workspace area",
            ),
            badge = if (liveState.dockVisible) t("Đang hiện", "Shown") else t("Đang ẩn", "Hidden"),
            keywords = listOf(
                "dock", "taskbar", "bar", "hide dock", "show dock",
                "thanh ứng dụng", "thanh ung dung", "ẩn dock", "an dock", "hiện dock", "hien dock", "thanh tác vụ", "thanh tac vu",
            ),
            pinyinInitials = "dock,tud",
        ),
        SpotlightItem(
            id = DexCommandIds.TOGGLE_TOP_BAR,
            category = SpotlightCategory.DEX_ACTION,
            title = if (liveState.topBarVisible) {
                t("Ẩn Thanh menu trên", "Hide Top Menu Bar")
            } else {
                t("Hiện Thanh menu trên", "Show Top Menu Bar")
            },
            subtitle = t(
                "Áp dụng cho cả 5 hồ sơ · Gồm trình đơn ZDesk, chia cửa sổ nhanh và khay trạng thái",
                "Applies across all 5 slots · Includes ZDesk menu, quick tiling, and status tray",
            ),
            badge = if (liveState.topBarVisible) t("Đang hiện", "Shown") else t("Đã tắt", "Off"),
            keywords = listOf(
                "topbar", "top bar", "menubar", "menu bar", "status bar",
                "thanh menu trên", "thanh menu tren", "thanh trên", "thanh tren", "thanh trạng thái", "thanh trang thai",
            ),
            pinyinInitials = "tmt,tt,tb,mb",
        ),
        SpotlightItem(
            id = DexCommandIds.OPEN_GUIDE,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Mở Hướng dẫn sử dụng ZDesk", "Open ZDesk User Guide"),
            subtitle = t(
                "Xem mẹo đa cửa sổ, hướng dẫn chuột phím và thông báo mới nhất",
                "View multi-window tips, mouse & keyboard controls, and latest announcements",
            ),
            badge = t("Hướng dẫn", "Guide"),
            keywords = listOf(
                "guide", "help", "manual", "tips", "zdesk",
                "hướng dẫn", "huong dan", "trợ giúp", "tro giup", "mẹo", "meo",
            ),
            pinyinInitials = "hd,hdsd,gd",
        ),
        SpotlightItem(
            id = DexCommandIds.OPEN_NOTIFICATIONS,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Mở Trung tâm thông báo", "Open Notification Center"),
            subtitle = t(
                "Xem thông báo đồng bộ từ điện thoại, sao chép mã OTP hoặc mở nhanh ứng dụng",
                "Check synced phone alerts, copy OTP codes, or jump straight to the source app",
            ),
            badge = if (liveState.unreadNotificationCount > 0) {
                t("${liveState.unreadNotificationCount} mới", "${liveState.unreadNotificationCount} new")
            } else {
                t("Thông báo", "Alerts")
            },
            keywords = listOf(
                "notification", "notifications", "message", "sms", "otp", "alerts",
                "thông báo", "thong bao", "trung tâm thông báo", "trung tam thong bao", "tin nhắn", "tin nhan", "mã otp", "ma otp",
            ),
            pinyinInitials = "tttb,tb,ntf",
        ),
        SpotlightItem(
            id = DexCommandIds.OPEN_CONTROL_CENTER,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Mở Trung tâm điều khiển", "Open Control Center"),
            subtitle = t(
                "Độ sáng, âm lượng, tần số quét, chia cửa sổ, giao diện Dock và công tắc nhanh",
                "Brightness, volume, refresh rate, tiling, Dock appearance, and quick toggles",
            ),
            badge = t("Điều khiển", "Control"),
            keywords = listOf(
                "control center", "settings", "brightness", "volume", "quick settings",
                "trung tâm điều khiển", "trung tam dieu khien", "độ sáng", "do sang", "âm lượng", "am luong",
            ),
            pinyinInitials = "ttdk,cc",
        ),
        SpotlightItem(
            id = DexCommandIds.OPEN_CONSOLE,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Quay lại Bảng điều khiển", "Return to Host Console"),
            subtitle = t(
                "Mở lại Bảng điều khiển trên điện thoại để quản lý truyền màn hình, hiển thị và nhật ký",
                "Return to the phone Host Console to manage casting, display profiles, and logs",
            ),
            badge = t("Điều khiển", "Console"),
            keywords = listOf(
                "console", "host", "main", "home", "settings",
                "bảng điều khiển", "bang dieu khien", "máy chủ", "may chu", "quay lại", "quay lai",
            ),
            pinyinInitials = "bdk,csl",
        ),
        SpotlightItem(
            id = DexCommandIds.EXIT_DEX,
            category = SpotlightCategory.DEX_ACTION,
            title = t("Thoát Bàn làm việc", "Exit Desktop"),
            subtitle = t(
                "Mở hộp thoại lưu hồ sơ và thoát an toàn phiên Bàn làm việc hiện tại",
                "Open the slot save dialog and safely exit the current desktop session",
            ),
            badge = t("Thoát", "Exit"),
            keywords = listOf(
                "exit", "quit", "leave", "close desktop",
                "thoát", "thoat", "rời bàn làm việc", "roi ban lam viec", "kết thúc", "ket thuc",
            ),
            pinyinInitials = "tblv,ex,qt",
        ),
    )
}
