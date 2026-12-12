package io.github.lengsukq.opaldesk.settings

import androidx.compose.ui.graphics.Color
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.search.OpalSpotlightEngine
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
    fun title(isZh: Boolean = false, isVi: Boolean = OpalLocalePolicy.isVietnamese()): String =
        if (isVi) titleVi else titleEn

    fun subtitle(isZh: Boolean = false, isVi: Boolean = OpalLocalePolicy.isVietnamese()): String =
        if (isVi) subtitleVi else subtitleEn
}

object DexSettingsCatalog {
    val allMeta: List<DexSettingsCategoryMeta> = listOf(
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.APPEARANCE,
            titleZh = "Appearance & Desktop",
            titleEn = "Appearance & Desktop",
            titleVi = "Giao diện & Bàn làm việc",
            subtitleZh = "Theme, wallpaper, desktop slots, widgets & language",
            subtitleEn = "Theme, wallpaper, desktop slots, widgets & language",
            subtitleVi = "Chủ đề kính mờ, hình nền, hồ sơ, tiện ích & ngôn ngữ",
            keywords = listOf(
                "appearance", "theme", "light", "dark", "wallpaper", "slot", "profile", "widget", "language", "locale",
                "giao diện", "giao dien", "hình nền", "hinh nen", "chủ đề", "chu de", "ngôn ngữ", "ngon ngu",
                "tiếng việt", "tieng viet", "hồ sơ", "ho so", "tiện ích bàn làm việc", "tien ich ban lam viec",
            ),
            badgeColor = Color(0xFF2563EB),
            glyph = ChromeGlyph.HOME_DESKTOP,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.THEME,
            titleZh = "Theme Center",
            titleEn = "Theme Center",
            titleVi = "Trung tâm Chủ đề",
            subtitleZh = "Accent colors, icon styles & theme schemes",
            subtitleEn = "Accent colors, icon styles & theme schemes",
            subtitleVi = "Màu nhấn Sapphire, kiểu biểu tượng & gói chủ đề",
            keywords = listOf(
                "theme center", "accent", "accent color", "icon style", "theme scheme", "sapphire", "glass",
                "trung tâm chủ đề", "trung tam chu de", "màu nhấn", "mau nhan", "biểu tượng", "bieu tuong",
                "gói chủ đề", "goi chu de", "kính mờ", "kinh mo",
            ),
            badgeColor = Color(0xFF7C3AED),
            glyph = ChromeGlyph.HOME_DESKTOP,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.DOCK,
            titleZh = "Top Bar & Dock",
            titleEn = "Top Bar & Dock",
            titleVi = "Thanh trên & Thanh ứng dụng",
            subtitleZh = "Top menu bar, Dock edge, size, glass style & floating orb",
            subtitleEn = "Top menu bar, Dock edge, size, glass style & floating orb",
            subtitleVi = "Thanh trạng thái trên, vị trí, kích cỡ, độ mờ kính & nút nổi",
            keywords = listOf(
                "topbar", "top bar", "menubar", "menu bar", "status bar",
                "dock", "taskbar", "size", "floating", "autohide", "glass", "frosted", "orb", "snap", "hover", "dim",
                "thanh ứng dụng", "thanh ung dung", "thanh trên", "thanh tren", "thanh menu trên", "thanh menu tren",
                "tự ẩn", "tu an", "nút nổi", "nut noi", "kính mờ", "kinh mo",
            ),
            badgeColor = Color(0xFF4F46E5),
            glyph = ChromeGlyph.APPS_GRID,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.DISPLAY_CAST,
            titleZh = "Display & Casting",
            titleEn = "Display & Casting",
            titleVi = "Hiển thị & Truyền màn hình",
            subtitleZh = "Clarity, DPI, FPS, wireless cast & auto screen-off",
            subtitleEn = "Clarity, DPI, FPS, wireless cast & auto screen-off",
            subtitleVi = "Độ nét, DPI, FPS, truyền không dây & tắt màn hình máy",
            keywords = listOf(
                "display", "resolution", "clarity", "dpi", "scale", "refresh", "fps", "cast", "wifi", "bitrate",
                "blackout", "screen off", "trackpad", "external", "monitor",
                "hiển thị", "hien thi", "độ phân giải", "do phan giai", "màn hình rời", "man hinh roi",
                "truyền màn hình", "truyen man hinh", "bàn di chuột", "ban di chuot", "tắt màn hình", "tat man hinh",
            ),
            badgeColor = Color(0xFF0284C7),
            glyph = ChromeGlyph.EXTERNAL_MONITOR,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.AUDIO,
            titleZh = "Audio & Media",
            titleEn = "Audio & Media",
            titleVi = "Âm thanh & Đa phương tiện",
            subtitleZh = "Phone speaker, cast audio routing & media permissions",
            subtitleEn = "Phone speaker, cast audio routing & media permissions",
            subtitleVi = "Loa điện thoại, tách luồng âm thanh & điều khiển phát nhạc",
            keywords = listOf(
                "audio", "sound", "speaker", "mute", "route", "split", "mic", "microphone", "media", "notification",
                "âm thanh", "am thanh", "loa", "loa điện thoại", "loa dien thoai", "micro", "tách âm", "tach am",
                "thông báo", "thong bao", "đa phương tiện", "da phuong tien",
            ),
            badgeColor = Color(0xFFE11D48),
            glyph = ChromeGlyph.MIC,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.INPUT_IME,
            titleZh = "Input & Keyboard",
            titleEn = "Input & Keyboard",
            titleVi = "Chuột, Bàn phím & Bộ gõ",
            subtitleZh = "Desktop IME, locked keyboard, key bindings & pointer speed",
            subtitleEn = "Desktop IME, locked keyboard, key bindings & pointer speed",
            subtitleVi = "Bộ gõ tiếng Việt, khóa bàn phím, ánh xạ phím & tốc độ chuột",
            keywords = listOf(
                "ime", "input", "keyboard", "lock", "binding", "mouse", "pointer", "trackpad", "sensitivity", "shortcut",
                "tablet", "stylus", "gamepad", "peripheral", "gesture",
                "chuột", "chuot", "bàn phím", "ban phim", "bộ gõ", "bo go", "phím tắt", "phim tat",
                "tốc độ con trỏ", "toc do con tro", "ngoại vi", "ngoai vi", "bàn di chuột", "ban di chuot",
            ),
            badgeColor = Color(0xFFD97706),
            glyph = ChromeGlyph.KEYBOARD,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.WINDOWS,
            titleZh = "Windows & Multitasking",
            titleEn = "Windows & Multitasking",
            titleVi = "Cửa sổ & Đa nhiệm",
            subtitleZh = "Layout restore, VD quota, input backend & multitasking",
            subtitleEn = "Layout restore, VD quota, input backend & multitasking",
            subtitleVi = "Nhớ bố cục, hạn mức màn hình ảo, chia ô & Điều phối tác vụ",
            keywords = listOf(
                "window", "windows", "multitask", "multitasking", "snap", "layout", "restore", "quota", "vd", "virtual display",
                "uhid", "backend", "drawer", "swap", "header", "traffic", "stage manager", "task groups",
                "cửa sổ", "cua so", "đa nhiệm", "da nhiem", "chia màn hình", "chia man hinh", "bố cục", "bo cuc",
                "điều phối tác vụ", "dieu phoi tac vu", "màn hình ảo", "man hinh ao", "hạn mức", "han muc",
            ),
            badgeColor = Color(0xFF16A34A),
            glyph = ChromeGlyph.EXPOSE,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.PLUGINS,
            titleZh = "Plugins",
            titleEn = "Plugins",
            titleVi = "Tiện ích mở rộng",
            subtitleZh = "Install, update & configure extensions",
            subtitleEn = "Install, update & configure extensions",
            subtitleVi = "Cài đặt, cập nhật & cấu hình tiện ích mở rộng",
            keywords = listOf(
                "plugin", "plugins", "extension", "extensions", "moonlight", "ipv6", "ddns",
                "tiện ích mở rộng", "tien ich mo rong", "tiện ích", "tien ich",
            ),
            badgeColor = Color(0xFF9333EA),
            glyph = ChromeGlyph.APPS_GRID,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.SYSTEM_DIAG,
            titleZh = "Engine & Diagnostics",
            titleEn = "Engine & Diagnostics",
            titleVi = "Nhân xử lý & Chẩn đoán",
            subtitleZh = "Shizuku/daemon status, logs & troubleshooting",
            subtitleEn = "Shizuku/daemon status, logs & troubleshooting",
            subtitleVi = "Trạng thái Shizuku/dịch vụ nền, nhật ký & hỏi đáp",
            keywords = listOf(
                "engine", "daemon", "shizuku", "root", "diagnostics", "logs", "upload", "faq", "help", "protocol",
                "nhân xử lý", "nhan xu ly", "dịch vụ nền", "dich vu nen", "tiến trình nền", "tien trinh nen",
                "chẩn đoán", "chan doan", "nhật ký", "nhat ky", "hỏi đáp", "hoi dap", "giao thức", "giao thuc",
            ),
            badgeColor = Color(0xFF64748B),
            glyph = ChromeGlyph.CONTROL_CENTER,
        ),
        DexSettingsCategoryMeta(
            category = DexSettingsCategory.ABOUT,
            titleZh = "About ZDesk",
            titleEn = "About ZDesk",
            titleVi = "Giới thiệu ZDesk",
            subtitleZh = "Version, build number & GitHub repository",
            subtitleEn = "Version, build number & GitHub repository",
            subtitleVi = "Phiên bản, mã bản dựng & kho mã nguồn GitHub",
            keywords = listOf(
                "about", "software", "source code", "release", "github", "version", "build number", "zdesk",
                "giới thiệu", "gioi thieu", "thông tin phần mềm", "thong tin phan mem", "phiên bản", "phien ban",
                "mã nguồn", "ma nguon", "mã bản dựng", "ma ban dung",
            ),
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
        val needleFolded = OpalSpotlightEngine.foldDiacritics(needle)
        return allMeta.filter { meta ->
            matches(meta.titleEn, needle, needleFolded) ||
                matches(meta.titleVi, needle, needleFolded) ||
                matches(meta.subtitleEn, needle, needleFolded) ||
                matches(meta.subtitleVi, needle, needleFolded) ||
                meta.keywords.any { matches(it, needle, needleFolded) }
        }.map { it.category }
    }

    private fun matches(text: String, needle: String, needleFolded: String): Boolean =
        text.lowercase(Locale.ROOT).contains(needle) ||
            OpalSpotlightEngine.foldDiacritics(text).contains(needleFolded)
}

fun DexSettingsCategory.meta(): DexSettingsCategoryMeta = DexSettingsCatalog.metaOf(this)

fun DexSettingsCategory.displayTitle(isZh: Boolean = false, isVi: Boolean = OpalLocalePolicy.isVietnamese()): String =
    meta().title(isZh = isZh, isVi = isVi)

fun DexSettingsCategory.displaySubtitle(isZh: Boolean = false, isVi: Boolean = OpalLocalePolicy.isVietnamese()): String =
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

/** Concise bi-locale selector for inline Desktop Settings panels. */
internal fun dexCopy(vi: String, en: String): String =
    OpalLocalePolicy.pick(vi = vi, en = en)
