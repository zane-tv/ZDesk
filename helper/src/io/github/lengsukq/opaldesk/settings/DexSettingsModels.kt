package io.github.lengsukq.opaldesk.settings

import androidx.compose.ui.graphics.Color
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.ui.ChromeGlyph
import java.util.Locale

enum class DexSettingsCategory {
    APPEARANCE,
    THEME,
    DOCK,
    DISPLAY_CAST,
    AUDIO,
    INPUT_IME,
    WINDOWS,
    SYSTEM_DIAG,
    PLUGINS,
    ABOUT,
}

enum class DexSettingsLayoutMode {
    COMPACT_PHONE,
    MEDIUM_TABLET,
    EXPANDED_PC,
}

/**
 * Pure responsive layout breakpoint classifier for ZDesk Settings:
 * - `< 520.dp`: single-pane phone flow (category list -> detail page)
 * - `520.dp..719.dp`: compact tablet dual-pane (188.dp sidebar)
 * - `>= 720.dp`: full PC / external monitor macOS-style dual-pane (244.dp sidebar for crisp Vietnamese labels)
 */
fun computeDexSettingsLayoutMode(widthDp: Float): DexSettingsLayoutMode = when {
    widthDp < 520f -> DexSettingsLayoutMode.COMPACT_PHONE
    widthDp < 720f -> DexSettingsLayoutMode.MEDIUM_TABLET
    else -> DexSettingsLayoutMode.EXPANDED_PC
}

data class DexSettingsCategoryMeta(
    val category: DexSettingsCategory,
    val titleZh: String,
    val titleEn: String,
    val titleVi: String,
    val subtitleZh: String,
    val subtitleEn: String,
    val subtitleVi: String,
    val keywords: List<String>,
    val badgeColor: Color,
    val glyph: ChromeGlyph,
) {
    fun title(isZh: Boolean, isVi: Boolean = OpalLocalePolicy.isVietnamese()): String = when {
        isVi -> titleVi
        isZh -> titleZh
        else -> titleEn
    }

    fun subtitle(isZh: Boolean, isVi: Boolean = OpalLocalePolicy.isVietnamese()): String = when {
        isVi -> subtitleVi
        isZh -> subtitleZh
        else -> subtitleEn
    }
}

object DexSettingsCatalog {
    val allMeta: List<DexSettingsCategoryMeta> = listOf(
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.APPEARANCE,
            titleZh = "外观与桌面",
            titleEn = "Appearance & Desktop",
            titleVi = "Giao diện & Bàn làm việc",
            subtitleZh = "主题、壁纸、桌面插槽、组件与语言",
            subtitleEn = "Theme, wallpaper, desktop slots, widgets & language",
            subtitleVi = "Chủ đề kính mờ, hình nền, hồ sơ, tiện ích & ngôn ngữ",
            keywords = listOf(
                "外观", "主题", "浅色", "深色", "暗色", "壁纸", "插槽", "方案", "组件", "商店", "语言", "中文", "英文",
                "appearance", "theme", "light", "dark", "wallpaper", "slot", "profile", "widget", "language", "locale",
                "giao diện", "hình nền", "chủ đề", "ngôn ngữ", "tiếng việt", "hồ sơ", "tiện ích",
            ),
            badgeColor = Color(0xFF2563EB),
            glyph = ChromeGlyph.HOME_DESKTOP,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.THEME,
            titleZh = "主题中心",
            titleEn = "Theme Center",
            titleVi = "Trung tâm Chủ đề",
            subtitleZh = "配色、图标风格与主题方案",
            subtitleEn = "Accent colors, icon styles & theme schemes",
            subtitleVi = "Màu nhấn Sapphire, kiểu biểu tượng & gói chủ đề",
            keywords = listOf(
                "强调色", "颜色", "图标风格", "主题中心", "theme center", "accent", "icon style", "theme scheme",
                "màu nhấn", "biểu tượng", "kính mờ", "sapphire",
            ),
            badgeColor = Color(0xFF7C3AED),
            glyph = ChromeGlyph.HOME_DESKTOP,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.DOCK,
            titleZh = "顶栏与 Dock 栏",
            titleEn = "Top Bar & Dock",
            titleVi = "Thanh trên & Thanh ứng dụng",
            subtitleZh = "顶部菜单栏、Dock 停靠、尺寸、玻璃质感与悬浮球",
            subtitleEn = "Top menu bar, Dock edge, size, glass style & floating orb",
            subtitleVi = "Thanh trạng thái trên, vị trí, kích cỡ, độ mờ kính & nút nổi",
            keywords = listOf(
                "顶栏", "顶部栏", "菜单栏", "状态栏", "topbar", "top bar", "menubar", "menu bar", "status bar",
                "dock", "底栏", "任务栏", "尺寸", "紧凑", "标准", "大号", "悬浮", "贴边", "自动隐藏", "搜索", "设置",
                "玻璃", "磨砂", "通透", "指示点", "小白点", "悬浮球", "吸附", "半透明",
                "taskbar", "size", "floating", "autohide", "glass", "frosted", "orb", "snap", "hover", "dim",
                "thanh ứng dụng", "thanh trên", "tự ẩn", "kính mờ",
            ),
            badgeColor = Color(0xFF4F46E5),
            glyph = ChromeGlyph.APPS_GRID,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.DISPLAY_CAST,
            titleZh = "显示与投屏",
            titleEn = "Display & Casting",
            titleVi = "Hiển thị & Truyền màn hình",
            subtitleZh = "清晰度、DPI、帧率、无线投屏与自动息屏",
            subtitleEn = "Clarity, DPI, FPS, wireless cast & auto screen-off",
            subtitleVi = "Độ nét, DPI, FPS, truyền không dây & tắt màn hình máy",
            keywords = listOf(
                "显示", "分辨率", "清晰度", "dpi", "缩放", "帧率", "fps", "投屏", "无线", "码率", "息屏", "黑屏", "触控板", "外接",
                "display", "resolution", "scale", "refresh", "cast", "wifi", "bitrate", "blackout", "trackpad", "external",
                "hiển thị", "độ phân giải", "màn hình rời", "truyền màn hình", "bàn di chuột", "tắt màn hình",
            ),
            badgeColor = Color(0xFF0284C7),
            glyph = ChromeGlyph.EXTERNAL_MONITOR,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.AUDIO,
            titleZh = "音频与媒体",
            titleEn = "Audio & Media",
            titleVi = "Âm thanh & Đa phương tiện",
            subtitleZh = "本机播放、投屏分流静音与媒体控制权限",
            subtitleEn = "Phone speaker, cast audio routing & media permissions",
            subtitleVi = "Loa điện thoại, tách luồng âm thanh & điều khiển phát nhạc",
            keywords = listOf(
                "音频", "声音", "扬声器", "本机播放", "便携屏", "静音", "分流", "麦克风", "媒体", "通知使用权",
                "audio", "sound", "speaker", "mute", "route", "split", "mic", "media", "notification",
                "âm thanh", "loa", "micro", "thông báo",
            ),
            badgeColor = Color(0xFFE11D48),
            glyph = ChromeGlyph.MIC,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.INPUT_IME,
            titleZh = "键鼠与输入法",
            titleEn = "Input & Keyboard",
            titleVi = "Chuột, Bàn phím & Bộ gõ",
            subtitleZh = "桌面输入法、锁定键盘、键鼠映射与灵敏度",
            subtitleEn = "Desktop IME, locked keyboard, key bindings & pointer speed",
            subtitleVi = "Bộ gõ tiếng Việt, khóa bàn phím, ánh xạ phím & tốc độ chuột",
            keywords = listOf(
                "输入法", "键盘", "锁定", "键鼠", "映射", "鼠标", "触控板", "灵敏度", "快捷键",
                "ime", "keyboard", "lock", "binding", "mouse", "pointer", "trackpad", "sensitivity", "shortcut",
                "数位板", "数位屏", "触控笔", "手柄", "tablet", "stylus", "gamepad",
                "chuột", "bàn phím", "bộ gõ", "phím tắt", "tốc độ con trỏ",
            ),
            badgeColor = Color(0xFFD97706),
            glyph = ChromeGlyph.KEYBOARD,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.WINDOWS,
            titleZh = "窗口与多任务",
            titleEn = "Windows & Multitasking",
            titleVi = "Cửa sổ & Đa nhiệm",
            subtitleZh = "布局记忆、虚拟屏配额、输入后端与分屏辅助",
            subtitleEn = "Layout restore, VD quota, input backend & multitasking",
            subtitleVi = "Nhớ bố cục, hạn mức màn hình ảo, chia ô & Điều phối tác vụ",
            keywords = listOf(
                "窗口", "多任务", "分屏", "缩放", "布局", "恢复", "虚拟屏", "配额", "uhid", "应用列表", "按钮", "互换", "红绿灯", "标题栏", "台前调度", "任务组", "stage manager", "task groups",
                "window", "multitask", "snap", "layout", "restore", "quota", "vd", "backend", "drawer", "swap", "header", "traffic",
                "cửa sổ", "đa nhiệm", "chia màn hình", "bố cục", "điều phối tác vụ",
            ),
            badgeColor = Color(0xFF16A34A),
            glyph = ChromeGlyph.EXPOSE,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.PLUGINS,
            titleZh = "插件中心",
            titleEn = "Plugins",
            titleVi = "Tiện ích mở rộng",
            subtitleZh = "按需安装、更新与插件配置",
            subtitleEn = "Install, update & configure extensions",
            subtitleVi = "Cài đặt, cập nhật & cấu hình tiện ích mở rộng",
            keywords = listOf("插件", "扩展", "moonlight", "ipv6", "ddns", "plugin", "extension", "tiện ích", "mở rộng"),
            badgeColor = Color(0xFF9333EA),
            glyph = ChromeGlyph.APPS_GRID,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.SYSTEM_DIAG,
            titleZh = "主机引擎与诊断",
            titleEn = "Engine & Diagnostics",
            titleVi = "Nhân xử lý & Chẩn đoán",
            subtitleZh = "Shizuku/守护进程状态、日志上传与常见问题",
            subtitleEn = "Shizuku/daemon status, logs & troubleshooting",
            subtitleVi = "Trạng thái Shizuku/dịch vụ nền, nhật ký & hỏi đáp",
            keywords = listOf(
                "引擎", "守护进程", "shizuku", "root", "诊断", "日志", "上传", "faq", "帮助", "协议",
                "engine", "daemon", "diagnostics", "logs", "upload", "help", "protocol",
                "nhân xử lý", "chẩn đoán", "nhật ký", "hỏi đáp",
            ),
            badgeColor = Color(0xFF64748B),
            glyph = ChromeGlyph.CONTROL_CENTER,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.ABOUT,
            titleZh = "关于 ZDesk",
            titleEn = "About ZDesk",
            titleVi = "Giới thiệu ZDesk",
            subtitleZh = "应用版本、构建号与 GitHub 仓库",
            subtitleEn = "Version, build number & GitHub repository",
            subtitleVi = "Phiên bản, mã bản dựng & kho mã nguồn GitHub",
            keywords = listOf("软件信息", "源码", "开源", "software", "source code", "release", "giới thiệu", "phiên bản", "zdesk", "opaldesk"),
            badgeColor = Color(0xFF2563EB),
            glyph = ChromeGlyph.EXTERNAL_MONITOR,
        ),
    )

    private val byCategory: Map<DexSettingsCategory, DexSettingsCategoryMeta> =
        allMeta.associateBy { it.category }

    fun metaOf(category: DexSettingsCategory): DexSettingsCategoryMeta =
        byCategory[category] ?: allMeta.first()

    fun filterCategories(query: String): List<DexSettingsCategory> {
        val needle = query.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) return DexSettingsCategory.entries
        return allMeta.filter { meta ->
            meta.titleZh.lowercase(Locale.ROOT).contains(needle) ||
                meta.titleEn.lowercase(Locale.ROOT).contains(needle) ||
                meta.titleVi.lowercase(Locale.ROOT).contains(needle) ||
                meta.subtitleZh.lowercase(Locale.ROOT).contains(needle) ||
                meta.subtitleEn.lowercase(Locale.ROOT).contains(needle) ||
                meta.subtitleVi.lowercase(Locale.ROOT).contains(needle) ||
                meta.keywords.any { it.lowercase(Locale.ROOT).contains(needle) }
        }.map { it.category }
    }
}

fun DexSettingsCategory.meta(): DexSettingsCategoryMeta = DexSettingsCatalog.metaOf(this)

fun DexSettingsCategory.displayTitle(isZh: Boolean, isVi: Boolean = OpalLocalePolicy.isVietnamese()): String =
    meta().title(isZh = isZh, isVi = isVi)

fun DexSettingsCategory.displaySubtitle(isZh: Boolean, isVi: Boolean = OpalLocalePolicy.isVietnamese()): String =
    meta().subtitle(isZh = isZh, isVi = isVi)

fun filterDexSettingsCategories(query: String): List<DexSettingsCategory> =
    DexSettingsCatalog.filterCategories(query)

internal fun isDexSettingsZh(languagePref: String): Boolean {
    val effective = OpalLocalePolicy.resolveEffectiveLanguageTag(
        pref = languagePref,
        systemLanguageTags = OpalLocalePolicy.readSystemLanguageTags(),
    )
    return effective == OpalLocalePolicy.LANG_ZH_CN
}

internal fun isDexSettingsVi(languagePref: String): Boolean {
    val effective = OpalLocalePolicy.resolveEffectiveLanguageTag(
        pref = languagePref,
        systemLanguageTags = OpalLocalePolicy.readSystemLanguageTags(),
    )
    return effective == OpalLocalePolicy.LANG_VI
}

/** Concise tri-locale selector for inline Desktop Settings panels. */
internal fun dexCopy(isZh: Boolean, vi: String, zh: String, en: String): String = when {
    OpalLocalePolicy.isVietnamese() -> vi
    isZh -> zh
    else -> en
}
