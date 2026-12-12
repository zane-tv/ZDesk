package io.github.lengsukq.opaldesk.settings

import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.search.OpalSpotlightEngine
import java.util.Locale

/** Bilingual English/Vietnamese index of settings that are always reachable in the detail pane. */
internal data class DexSettingResult(
    val category: DexSettingsCategory,
    val titleVi: String,
    val titleEn: String,
) {
    fun title(isZh: Boolean = false): String = OpalLocalePolicy.pick(vi = titleVi, en = titleEn)
}

internal object DexSettingsSearchIndex {
    private val entries = listOf(
        DexSettingResult(DexSettingsCategory.APPEARANCE, "Hồ sơ cấu hình (1–5)", "Profile Slots (1–5)"),
        DexSettingResult(DexSettingsCategory.APPEARANCE, "Tự khôi phục bố cục Bàn làm việc", "Auto-restore Desktop Layout"),
        DexSettingResult(DexSettingsCategory.APPEARANCE, "Tự chọn hồ sơ theo màn hình", "Auto-match slot by display"),
        DexSettingResult(DexSettingsCategory.APPEARANCE, "Tiện ích Bàn làm việc", "Desktop Widgets"),
        DexSettingResult(DexSettingsCategory.APPEARANCE, "Kho tiện ích", "Widget Store"),
        DexSettingResult(DexSettingsCategory.APPEARANCE, "Sửa Bàn làm việc", "Edit Desktop"),
        DexSettingResult(DexSettingsCategory.APPEARANCE, "Ngôn ngữ", "Language"),
        DexSettingResult(DexSettingsCategory.DOCK, "Vị trí Thanh ứng dụng", "Dock Position"),
        DexSettingResult(DexSettingsCategory.DOCK, "Bố cục & Thanh công cụ", "Layout & toolbars"),
        DexSettingResult(DexSettingsCategory.DOCK, "Giao diện Thanh trạng thái trên pin giờ tiêu đề", "Menu bar appearance battery time title"),
        DexSettingResult(DexSettingsCategory.DOCK, "Hiển thị Thanh ứng dụng", "Show Dock"),
        DexSettingResult(DexSettingsCategory.DOCK, "Hiển thị Thanh trạng thái trên", "Show Top Menu Bar"),
        DexSettingResult(DexSettingsCategory.DOCK, "Cạnh neo", "Dock Edge"),
        DexSettingResult(DexSettingsCategory.DOCK, "Chế độ Nút nổi", "Floating Orb"),
        DexSettingResult(DexSettingsCategory.DOCK, "Bật chế độ Nút nổi", "Enable Floating Orb"),
        DexSettingResult(DexSettingsCategory.DOCK, "Độ đậm Nút nổi", "Orb Opacity"),
        DexSettingResult(DexSettingsCategory.DOCK, "Tự bám cạnh màn hình", "Auto-snap to edge"),
        DexSettingResult(DexSettingsCategory.DOCK, "Tự mở khi rê con trỏ", "Expand on pointer hover"),
        DexSettingResult(DexSettingsCategory.DOCK, "Làm mờ khi chờ", "Dim when idle"),
        DexSettingResult(DexSettingsCategory.DOCK, "Kích cỡ & Kiểu dáng", "Size & Style"),
        DexSettingResult(DexSettingsCategory.DOCK, "Kích cỡ Thanh ứng dụng", "Dock Size"),
        DexSettingResult(DexSettingsCategory.DOCK, "Chất liệu kính mờ", "Glass Finish"),
        DexSettingResult(DexSettingsCategory.DOCK, "Kiểu thanh nổi bo tròn", "Floating Pill Style"),
        DexSettingResult(DexSettingsCategory.DOCK, "Tự ẩn Thanh ứng dụng", "Auto-hide Dock"),
        DexSettingResult(DexSettingsCategory.DOCK, "Thành phần hiển thị", "Dock Elements"),
        DexSettingResult(DexSettingsCategory.DOCK, "Hiện nút tìm kiếm", "Show Search Button"),
        DexSettingResult(DexSettingsCategory.DOCK, "Hiện nút cài đặt", "Show Settings Button"),
        DexSettingResult(DexSettingsCategory.DOCK, "Hiện ứng dụng đang mở", "Show Running Apps"),
        DexSettingResult(DexSettingsCategory.DOCK, "Hiện chấm báo đang chạy", "Show Running Dots"),
        DexSettingResult(DexSettingsCategory.DOCK, "Đặt lại Thanh ứng dụng mặc định", "Reset Default Dock"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Độ phân giải, DPI & Tần số quét", "Display & DPI"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tần số khung hình mục tiêu (FPS)", "Target FPS"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tỉ lệ DPI nội dung cửa sổ", "Window DPI Scale"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "DPI tùy chỉnh toàn cục", "Global Custom DPI"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Độ sắc nét kết xuất cửa sổ", "Window Clarity"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tỉ lệ giao diện màn hình rời", "External UI Scale"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tỉ lệ giao diện Bàn làm việc", "Desktop UI scale"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tỉ lệ giao diện màn hình máy", "Local UI Scale"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Xuất nguyên bản 1:1 màn hình rời", "External Native 1:1"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tự áp dụng độ phân giải tùy chỉnh", "Auto-apply Custom Resolution"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Truyền màn hình & Tự động hóa", "Wireless Cast"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Truyền màn hình không dây (Wi-Fi TLS)", "Wireless Cast (Wi-Fi TLS)"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tốc độ bit mặc định", "Default Cast Bitrate"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tự tắt màn hình điện thoại khi truyền", "Auto screen-off on cast"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tự mở Bàn di chuột khi cắm màn hình rời", "Auto-open Trackpad"),
        DexSettingResult(DexSettingsCategory.DISPLAY_CAST, "Tự vào Bàn làm việc khi mở ứng dụng", "Auto-Enter DeX on Launch"),
        DexSettingResult(DexSettingsCategory.AUDIO, "Âm thanh đầu ra & Truyền màn hình", "Audio Output"),
        DexSettingResult(DexSettingsCategory.AUDIO, "Chế độ tách luồng âm thanh", "Cast Audio Routing Mode"),
        DexSettingResult(DexSettingsCategory.AUDIO, "Nhận micro từ máy tính", "Remote Microphone"),
        DexSettingResult(DexSettingsCategory.AUDIO, "Camera ảo từ máy tính", "Remote Camera"),
        DexSettingResult(DexSettingsCategory.AUDIO, "Quyền Thông báo & Đa phương tiện", "Notification Access"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Bộ gõ (IME)", "Input Method"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Vị trí hiện bàn phím ảo", "Keyboard Display Location"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Thiết bị ngoại vi & Phím tắt", "External Input & Shortcuts"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Ánh xạ phím & chuột", "Key & Mouse Bindings"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Độ nhạy Bàn di chuột ảo", "Trackpad & Pointer Speed"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Màn hình mặc định cho chuột rời", "Default Mouse Target"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Định tuyến ngoại vi gốc (Beta)", "Native Peripheral Routing (Beta)"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Chẩn đoán thiết bị ngoại vi", "Peripheral Diagnostics"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Cử chỉ điều hướng màn hình rời (Beta)", "External Navigation Gestures (Beta)"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Phím tắt toàn cục", "Global Shortcuts"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Cử chỉ cảm ứng Bàn làm việc", "Desktop touch gestures"),
        DexSettingResult(DexSettingsCategory.INPUT_IME, "Bật cử chỉ đa điểm", "Enable multi-touch gestures"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Cửa sổ & Đa nhiệm", "Windows & Multitasking"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Kích thước cửa sổ mặc định", "Default App Window Size"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Theo hướng xoay của ứng dụng", "Follow App Orientation"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Nhớ cửa sổ", "Remember App Window"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Điều phối tác vụ", "Stage Manager"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Đảo nút tiêu đề trái/phải", "Swap Window Header Buttons"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Giữ bố cục cửa sổ khi thoát", "Keep Layout on Exit"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Hạn mức cửa sổ hoạt động đồng thời (VirtualDisplay)", "Active Window Pool Quota"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Hậu phương nhập liệu cửa sổ", "Window Input Backend"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Chế độ nhập chuột", "Mouse Compatibility"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Bàn làm việc & Bảo trì", "Desktop & Maintenance"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Sắp xếp ứng dụng theo tần suất dùng", "Sort Apps by Usage"),
        DexSettingResult(DexSettingsCategory.WINDOWS, "Hiện biểu tượng Hướng dẫn trên Bàn làm việc", "Show Guide Icon"),
        DexSettingResult(DexSettingsCategory.SYSTEM_DIAG, "Nhân xử lý & Kích hoạt", "Engine & Activation"),
        DexSettingResult(DexSettingsCategory.SYSTEM_DIAG, "Tự kích hoạt qua Shizuku khi khởi động", "Auto-activate via Shizuku"),
        DexSettingResult(DexSettingsCategory.SYSTEM_DIAG, "Tự thử kích hoạt qua Root khi khởi động", "Auto-activate via Root"),
        DexSettingResult(DexSettingsCategory.SYSTEM_DIAG, "Chẩn đoán & Trợ giúp", "Diagnostics & Help"),
        DexSettingResult(DexSettingsCategory.SYSTEM_DIAG, "Tải lên nhật ký chẩn đoán", "Upload Logs"),
        DexSettingResult(DexSettingsCategory.SYSTEM_DIAG, "Câu hỏi thường gặp (FAQ)", "FAQ"),
        DexSettingResult(DexSettingsCategory.SYSTEM_DIAG, "Phiên bản giao thức", "Protocol version"),
        DexSettingResult(DexSettingsCategory.ABOUT, "Phiên bản", "Version"),
        DexSettingResult(DexSettingsCategory.ABOUT, "Mã bản dựng", "Build number"),
        DexSettingResult(DexSettingsCategory.ABOUT, "Kho mã nguồn GitHub", "GitHub repository"),
        DexSettingResult(DexSettingsCategory.PLUGINS, "Tiện ích mở rộng", "Plugin Center"),
        DexSettingResult(DexSettingsCategory.PLUGINS, "Truyền phát Moonlight", "Moonlight streaming"),
        DexSettingResult(DexSettingsCategory.PLUGINS, "Điều khiển từ xa IPv6", "IPv6 public remote access"),
        DexSettingResult(DexSettingsCategory.PLUGINS, "Tên miền động DDNS", "DDNS Dynamic DNS"),
        DexSettingResult(DexSettingsCategory.THEME, "Màu nhấn giao diện", "Accent color"),
        DexSettingResult(DexSettingsCategory.THEME, "Khôi phục màu nhấn mặc định", "Reset accent"),
        DexSettingResult(DexSettingsCategory.APPEARANCE, "Chủ đề & Hình nền", "Theme & Wallpaper"),
        DexSettingResult(DexSettingsCategory.THEME, "Chủ đề & Hình nền", "Theme & Wallpaper"),
        DexSettingResult(DexSettingsCategory.THEME, "Kiểu biểu tượng ứng dụng", "App icon style"),
        DexSettingResult(DexSettingsCategory.THEME, "Gói chủ đề đã lưu", "Theme schemes"),
        DexSettingResult(DexSettingsCategory.THEME, "Hình nền tùy chỉnh", "Custom wallpaper"),
        DexSettingResult(DexSettingsCategory.THEME, "Đang dùng hình nền video", "Video wallpaper"),
    )

    fun search(query: String): List<DexSettingResult> {
        val rawTerms = query.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotBlank() }
        if (rawTerms.isEmpty()) return emptyList()
        val foldedTerms = rawTerms.map { OpalSpotlightEngine.foldDiacritics(it) }
        val normalized = query.trim().lowercase(Locale.ROOT)
        val normalizedFolded = OpalSpotlightEngine.foldDiacritics(normalized)
        return entries.filter { result ->
            val combinedRaw = "${result.titleVi} ${result.titleEn}".lowercase(Locale.ROOT)
            val combinedFolded = OpalSpotlightEngine.foldDiacritics(combinedRaw)
            rawTerms.indices.all { idx ->
                rawTerms[idx] in combinedRaw || foldedTerms[idx] in combinedFolded
            }
        }.sortedBy { result ->
            val viLower = result.titleVi.lowercase(Locale.ROOT)
            val enLower = result.titleEn.lowercase(Locale.ROOT)
            val viFolded = OpalSpotlightEngine.foldDiacritics(viLower)
            val enFolded = OpalSpotlightEngine.foldDiacritics(enLower)
            when {
                viLower == normalized || enLower == normalized || viFolded == normalizedFolded || enFolded == normalizedFolded -> 0
                viLower.startsWith(normalized) || enLower.startsWith(normalized) ||
                    viFolded.startsWith(normalizedFolded) || enFolded.startsWith(normalizedFolded) -> 1
                else -> 2
            }
        }
    }
}
