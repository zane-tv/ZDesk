package io.github.lengsukq.opaldesk.widgets

import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy

/**
 * Built-in 2-icon-slot Dock-dedicated widgets (2x1 horizontal / 1x2 vertical capsule).
 * Managed from the Desktop Widget Store under the dedicated "Dock" category.
 */
enum class DockWidgetType(
    val id: String,
    val accentColorHex: Long,
    val titleVi: String,
    val titleEn: String,
    val subtitleVi: String,
    val subtitleEn: String,
    val badgeVi: String,
    val badgeEn: String,
) {
    PERF_POWER(
        id = "dock_perf_power",
        accentColorHex = 0xFF38BDF8,
        titleVi = "Hiệu năng & Công suất",
        titleEn = "Perf & Power Monitor",
        subtitleVi = "Công suất thực (W), nhiệt độ pin & thanh tải CPU/GPU",
        subtitleEn = "Live wattage (W), battery temperature & dual CPU/GPU bars",
        badgeVi = "Công suất · Tải",
        badgeEn = "Telemetry",
    ),
    TIME_STATUS_COMBO(
        id = "dock_time_status",
        accentColorHex = 0xFF6366F1,
        titleVi = "Giờ & Trạng thái 3 trong 1",
        titleEn = "Time & Status Pill",
        subtitleVi = "Đồng hồ rõ nét cùng công suất pin và tải CPU",
        subtitleEn = "Crisp clock paired with battery wattage and CPU load",
        badgeVi = "Đề xuất · 3 trong 1",
        badgeEn = "All-in-One",
    ),
    BATTERY_CHARGE(
        id = "dock_battery_charge",
        accentColorHex = 0xFF22C55E,
        titleVi = "Pin & Sạc nhanh",
        titleEn = "Battery & Fast Charge",
        subtitleVi = "Vòng báo pin cùng công suất sạc/xả (W) và nhiệt độ",
        subtitleEn = "Mini battery ring with live charge/discharge wattage & temp",
        badgeVi = "Sạc nhanh",
        badgeEn = "Power",
    ),
    MINI_MEDIA(
        id = "dock_mini_media",
        accentColorHex = 0xFFF43F5E,
        titleVi = "Điều khiển nhạc mini",
        titleEn = "Mini Media Controls",
        subtitleVi = "Đồng bộ ảnh bìa album, phát/tạm dừng và chuyển bài nhanh",
        subtitleEn = "Synced album art with instant play/pause and next track",
        badgeVi = "Phương tiện",
        badgeEn = "Media",
    ),
    TIME_WEATHER(
        id = "dock_time_weather",
        accentColorHex = 0xFF0EA5E9,
        titleVi = "Giờ & Thời tiết",
        titleEn = "Time & Weather Pill",
        subtitleVi = "Hiển thị giờ, ngày và thời tiết trực tiếp trong viên kính gọn",
        subtitleEn = "Clock, date and live local weather in a compact glass pill",
        badgeVi = "Thời tiết",
        badgeEn = "Weather",
    ),
    NET_FPS(
        id = "dock_net_fps",
        accentColorHex = 0xFFA855F7,
        titleVi = "Tốc độ mạng & Tần số quét",
        titleEn = "Net Speed & Refresh",
        subtitleVi = "Tốc độ tải xuống/tải lên trực tiếp cùng tần số quét (Hz)",
        subtitleEn = "Live download/upload throughput alongside display Hz",
        badgeVi = "Mạng · Hz",
        badgeEn = "Net & Hz",
    ),
    TALLY(
        id = "dock_tally",
        accentColorHex = 0xFF419989,
        titleVi = "Bộ đếm nhanh",
        titleEn = "Tally Counter",
        subtitleVi = "Cộng trừ nhanh ngay trên thanh ứng dụng, tự lưu cục bộ khi rời Bàn làm việc.",
        subtitleEn = "Count items or practice reps without leaving the Dock. Your tally is saved locally.",
        badgeVi = "Ngoại tuyến",
        badgeEn = "Offline",
    );

    val titleZh: String get() = titleEn
    val subtitleZh: String get() = subtitleEn
    val badgeZh: String get() = badgeEn

    val hasOwnTapActions: Boolean get() = this == MINI_MEDIA || this == TALLY
    val needsTelemetry: Boolean get() = !hasOwnTapActions

    fun title(isZh: Boolean): String = OpalLocalePolicy.pick(vi = titleVi, en = titleEn)
    fun subtitle(isZh: Boolean): String = OpalLocalePolicy.pick(vi = subtitleVi, en = subtitleEn)
    fun badge(isZh: Boolean): String = OpalLocalePolicy.pick(vi = badgeVi, en = badgeEn)

    companion object {
        fun fromId(rawId: String): DockWidgetType? =
            entries.firstOrNull { it.id == rawId.trim() }

        fun resolveActive(ids: List<String>): List<DockWidgetType> =
            ids.asSequence()
                .mapNotNull { fromId(it) }
                .distinct()
                .toList()
    }
}
