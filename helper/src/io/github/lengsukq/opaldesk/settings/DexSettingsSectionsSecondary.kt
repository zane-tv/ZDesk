package io.github.lengsukq.opaldesk.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.BridgeClient
import io.github.lengsukq.opaldesk.notifications.OpalNotificationStore
import io.github.lengsukq.opaldesk.prefs.AppPrefs
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.prefs.ProfileConfigStore
import io.github.lengsukq.opaldesk.protocol.BridgeProtocol
import io.github.lengsukq.opaldesk.ui.DexImeCatalog
import io.github.lengsukq.opaldesk.ui.DexImeOption
import io.github.lengsukq.opaldesk.ui.OpalButton
import io.github.lengsukq.opaldesk.ui.OpalGlassSlider
import io.github.lengsukq.opaldesk.ui.OpalPalette
import io.github.lengsukq.opaldesk.ui.OpalSegmentedRow
import io.github.lengsukq.opaldesk.ui.OpalStatusBadge
import io.github.lengsukq.opaldesk.ui.OpalSwitchRow
import io.github.lengsukq.opaldesk.ui.HostAudioPreferenceSelector
import io.github.lengsukq.opaldesk.ui.OpalText
import java.util.Locale

@Composable
internal fun DexAudioSettingsSection(
    bridge: BridgeClient,
    isZh: Boolean,
) {
    val ctx = LocalContext.current
    val status by bridge.statusFlow.collectAsState()
    val forcePhoneSpeaker by AppPrefs.forcePhoneSpeakerFlow.collectAsState()
    val audioRouteMode by AppPrefs.audioRouteModeFlow.collectAsState()
    val remoteMicEnabled by AppPrefs.remoteMicEnabledFlow.collectAsState()
    val remoteCameraEnabled by AppPrefs.remoteCameraEnabledFlow.collectAsState()
    val notifAccessGranted by OpalNotificationStore.accessGrantedFlow.collectAsState()

    val canUseRootCamera = status.connected && status.rootEnhanced
    val effectiveCamera = canUseRootCamera && remoteCameraEnabled

    // 1. Audio Output & Cast Mute Routing
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Âm thanh đầu ra & Truyền màn hình", "音频输出与投屏", "Audio Output"),
    ) {
        HostAudioPreferenceSelector()
        DexSettingsDivider()
        OpalText(
            text = dexCopy(isZh, "Chế độ tách luồng âm thanh", "投屏音频分流模式", "Cast Audio Routing Mode"),
            fontSize = 12.5.sp,
            color = OpalPalette.TextSecondary,
        )
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Tắt tiếng điện thoại", "Tách theo ứng dụng")
                isZh -> listOf("投屏时本机静音", "按应用智能分流")
                else -> listOf("Mute Host on Cast", "Split by App")
            },
            selectedIndex = audioRouteMode.coerceIn(
                BridgeProtocol.AudioRoute.ALL_TO_DEX,
                BridgeProtocol.AudioRoute.SPLIT_BY_APP,
            ),
            onSelect = { mode ->
                bridge.setAudioRouteModeAsync(ctx, mode) {
                    Toast.makeText(
                        ctx,
                        if (mode == BridgeProtocol.AudioRoute.ALL_TO_DEX) {
                            dexCopy(isZh, "Đã chuyển sang tắt tiếng điện thoại khi truyền (toàn bộ sang máy nhận)", "已切换为投屏时本机静音（全部传至接收端）", "Host muted during cast (all audio to receiver)")
                        } else {
                            dexCopy(isZh, "Đã chuyển sang tách âm thanh theo từng ứng dụng", "已切换为按应用智能分流", "Switched to per-app split audio")
                        },
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
        DexSettingsDivider()
        OpalSwitchRow(
            title = dexCopy(isZh, "Nhận micro từ máy tính", "接收端麦克风回传", "Remote Microphone"),
            subtitle = "",
            checked = remoteMicEnabled,
            onCheckedChange = { enabled ->
                bridge.setRemoteMediaConfigAsync(ctx, enabled, effectiveCamera)
            },
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Camera ảo từ máy tính", "虚拟摄像头回传", "Remote Camera"),
            subtitle = if (canUseRootCamera) "" else dexCopy(isZh, "Cần bật Tăng cường Root", "需开启 Root 增强", "Requires Root enhancement"),
            checked = effectiveCamera,
            onCheckedChange = { enabled ->
                if (enabled && !canUseRootCamera) {
                    Toast.makeText(
                        ctx,
                        dexCopy(isZh, "Cần bật chế độ Tăng cường Root để dùng camera ảo", "需要启用 Root 增强模式才能使用虚拟摄像头", "Root enhancement required for virtual camera"),
                        Toast.LENGTH_SHORT,
                    ).show()
                    return@OpalSwitchRow
                }
                bridge.setRemoteMediaConfigAsync(ctx, remoteMicEnabled, enabled)
            },
        )
    }

    // 2. Media Control & Notification Listener Permission
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Quyền Thông báo & Đa phương tiện", "通知与媒体权限", "Notification Access"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OpalStatusBadge(
                    label = if (notifAccessGranted) {
                        dexCopy(isZh, "Đã cấp quyền truy cập thông báo", "通知使用权已授权", "Notification Access Granted")
                    } else {
                        dexCopy(isZh, "Chưa cấp quyền thông báo", "未授予通知使用权", "Notification Access Needed")
                    },
                    color = if (notifAccessGranted) OpalPalette.AccentEmerald else OpalPalette.AccentAmber,
                )
                OpalText(
                    text = if (notifAccessGranted) {
                        dexCopy(isZh, "Điều khiển phát nhạc và đồng bộ thông báo đang hoạt động", "媒体播放控制与跨设备通知同步已正常工作", "Media session controls and notification sync are active")
                    } else {
                        dexCopy(isZh, "Nhấn nút bên cạnh để mở cài đặt hệ thống và bật quyền cho ZDesk", "点击右侧按钮前往系统设置勾选 ZDesk", "Tap to grant Notification Access for ZDesk in system settings")
                    },
                    fontSize = 11.5.sp,
                    color = OpalPalette.TextSecondary,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                OpalButton(
                    label = if (notifAccessGranted) dexCopy(isZh, "Quản lý", "管理权限", "Manage") else dexCopy(isZh, "Cấp quyền", "一键授权", "Grant Now"),
                    compact = true,
                    filled = !notifAccessGranted,
                    accent = if (notifAccessGranted) OpalPalette.AccentEmerald else OpalPalette.AccentBlue,
                    onClick = { OpalNotificationStore.openNotificationAccessSettings(ctx) },
                )
                OpalButton(
                    label = dexCopy(isZh, "Làm mới", "刷新状态", "Refresh"),
                    compact = true,
                    filled = false,
                    accent = OpalPalette.AccentCyan,
                    onClick = { OpalNotificationStore.refreshAccessState(ctx) },
                )
            }
        }
    }
    val desktopTheme by androidx.compose.runtime.remember(ctx) { io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.observe(ctx) }.collectAsState()
    DexSettingsGroupCard(title = dexCopy(isZh, "Cử chỉ cảm ứng Bàn làm việc", "桌面触控手势", "Desktop touch gestures"),
        subtitle = dexCopy(isZh, "Chỉ hiệu lực ở vùng trống Bàn làm việc, không chặn cử chỉ trong ứng dụng", "仅在桌面空白区域生效，不拦截应用内手势", "Works on empty desktop space without intercepting app gestures")) {
        OpalSwitchRow(title = dexCopy(isZh, "Bật cử chỉ đa điểm", "启用多指手势", "Enable multi-touch gestures"),
            subtitle = dexCopy(isZh, "3 ngón vuốt lên: Tổng quan · Vuốt ngang: Đổi nhóm tác vụ · Chụm: Hiện màn hình chính", "三指上滑：调度中心 · 左右滑：切换任务组 · 捏合：显示桌面", "Three fingers: up for overview, sideways for stages, pinch for desktop"),
            checked = desktopTheme.desktopGestures,
            onCheckedChange = { enabled -> io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.update(ctx) { it.copy(desktopGestures = enabled) } })
    }
}

@Composable
internal fun DexInputImeSettingsSection(
    bridge: BridgeClient,
    isZh: Boolean,
    onOpenKeyBindings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val imeState by bridge.imeStateFlow.collectAsState()
    val inputBindings by bridge.inputBindingsFlow.collectAsState()
    val dexImeDisplayMode by AppPrefs.dexImeDisplayModeFlow.collectAsState()
    val lockedImeId by AppPrefs.dexLockedImeIdFlow.collectAsState()
    val muteHostOnCast by AppPrefs.muteHostImeOnCastFlow.collectAsState()
    val hardKbdMode by AppPrefs.hardKbdSoftImeModeFlow.collectAsState()
    val autoBridgeOnCast by AppPrefs.autoBridgeImeOnCastFlow.collectAsState()
    val trackpadSensitivity by AppPrefs.trackpadSensitivityFlow.collectAsState()
    val mouseTarget by AppPrefs.mouseTargetFlow.collectAsState()
    val globalShortcuts by AppPrefs.globalShortcutsEnabledFlow.collectAsState()

    var localImes by remember { mutableStateOf<List<DexImeOption>>(emptyList()) }
    LaunchedEffect(Unit) {
        localImes = DexImeCatalog.loadLocalEnabledImes(ctx)
        bridge.refreshDexImeStateAsync()
    }
    val imeOptions = remember(localImes, imeState.enabledImeIds, lockedImeId, imeState.currentImeId) {
        DexImeCatalog.mergeOptions(
            localOptions = localImes,
            daemonEnabledIds = imeState.enabledImeIds,
            lockedImeId = lockedImeId,
            currentSystemImeId = imeState.currentImeId,
        )
    }

    // 1. Converged Input Method (Display Location + Auto/Locked System IME)
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Bộ gõ (IME)", "输入法", "Input Method"),
    ) {
        OpalText(
            text = dexCopy(isZh, "Vị trí hiện bàn phím ảo", "输入法显示位置", "Keyboard Display Location"),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = OpalPalette.TextPrimary,
        )
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Tự động", "Trong cửa sổ", "Màn hình máy")
                isZh -> listOf(
                    DexImeCatalog.displayModeTitle(BridgeProtocol.DexImeDisplayMode.AUTO),
                    DexImeCatalog.displayModeTitle(BridgeProtocol.DexImeDisplayMode.ALWAYS_LOCAL),
                    DexImeCatalog.displayModeTitle(BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST),
                )
                else -> listOf("Auto", "In Window", "Phone Screen")
            },
            selectedIndex = dexImeDisplayMode.coerceIn(
                BridgeProtocol.DexImeDisplayMode.AUTO,
                BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST,
            ),
            onSelect = { nextMode ->
                bridge.setDexImeConfigAsync(
                    ctx = ctx,
                    displayMode = nextMode,
                    lockedImeId = lockedImeId,
                    muteHostOnCast = muteHostOnCast,
                    showWithHardKbd = hardKbdMode,
                    autoBridgeImeOnCast = autoBridgeOnCast,
                )
            },
        )
        OpalText(
            text = when {
                OpalLocalePolicy.isVietnamese(ctx) -> when (dexImeDisplayMode) {
                    BridgeProtocol.DexImeDisplayMode.ALWAYS_LOCAL ->
                        "Luôn hiện bộ gõ hệ thống ngay trong cửa sổ ứng dụng trên Bàn làm việc và màn hình rời"
                    BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST ->
                        "Luôn chuyển bàn phím ảo về màn hình điện thoại (tiện khi gõ cùng Bàn di chuột)"
                    else ->
                        "Tự động: hiện bộ gõ trong cửa sổ khi dùng màn hình rời/bàn phím cứng, về máy khi chạm cảm ứng và dùng bộ gõ máy nhận khi truyền màn hình"
                }
                isZh -> DexImeCatalog.displayModeDescription(dexImeDisplayMode)
                else -> when (dexImeDisplayMode) {
                    BridgeProtocol.DexImeDisplayMode.ALWAYS_LOCAL ->
                        "Always render the system IME natively inside app windows on local ZDesk and external displays"
                    BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST ->
                        "Always route soft keyboards back to the phone screen (ideal for phone trackpad typing)"
                    else ->
                        "Auto: native in-window IME on external displays & physical keyboards, full-width phone IME on local touch, receiver IME on cast"
                }
            },
            fontSize = 11.5.sp,
            color = OpalPalette.TextSecondary,
        )
        DexSettingsDivider()
        val displayChoices = listOf("" to dexCopy(isZh, "Tự động", "自动（推荐）", "Auto")) +
            imeOptions.take(3).map { it.id to it.label }
        val selectedImeIdx = displayChoices.indexOfFirst { it.first == lockedImeId }.let { if (it >= 0) it else 0 }
        OpalSegmentedRow(
            options = displayChoices.map { it.second.take(10) },
            selectedIndex = selectedImeIdx,
            onSelect = { idx ->
                bridge.setDexImeConfigAsync(
                    ctx = ctx,
                    displayMode = dexImeDisplayMode,
                    lockedImeId = displayChoices[idx].first,
                    muteHostOnCast = muteHostOnCast,
                    showWithHardKbd = hardKbdMode,
                    autoBridgeImeOnCast = autoBridgeOnCast,
                )
            },
        )
    }

    // 2. Key Bindings, Pointer & Trackpad
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Thiết bị ngoại vi & Phím tắt", "外接设备与快捷键", "External Input & Shortcuts"),
    ) {
        DexSettingsActionRow(
            title = dexCopy(isZh, "Ánh xạ phím & chuột", "键鼠映射", "Key & Mouse Bindings"),
            subtitle = dexCopy(isZh, "${inputBindings.size} quy tắc", "${inputBindings.size} 条规则", "${inputBindings.size} rules"),
            actionLabel = dexCopy(isZh, "Sửa", "编辑", "Edit"),
            filled = true,
            onClick = {
                onDismiss()
                onOpenKeyBindings()
            },
        )
        DexSettingsDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OpalText(text = dexCopy(isZh, "Độ nhạy Bàn di chuột ảo", "虚拟触控板灵敏度", "Virtual Trackpad Speed"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            OpalStatusBadge(label = String.format(Locale.US, "%.2fx", trackpadSensitivity), color = OpalPalette.AccentAmber)
        }
        io.github.lengsukq.opaldesk.ui.OpalNumericControl(
            value = trackpadSensitivity, range = AppPrefs.MIN_TRACKPAD_SENSITIVITY..AppPrefs.MAX_TRACKPAD_SENSITIVITY,
            defaultValue = AppPrefs.DEFAULT_TRACKPAD_SENSITIVITY, suffix = "×", decimals = 2,
            onCommit = { AppPrefs.setTrackpadSensitivity(ctx, it) },
        )
        DexSettingsDivider()
        io.github.lengsukq.opaldesk.ui.MousePointerSettings()
        DexSettingsDivider()
        OpalText(text = dexCopy(isZh, "Màn hình mặc định cho chuột rời", "外接鼠标默认目标屏", "Default Mouse Target"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Màn hình điện thoại", "Màn hình rời")
                isZh -> listOf("手机本机屏", "外接桌面屏")
                else -> listOf("Host Screen", "External Display")
            },
            selectedIndex = mouseTarget.coerceIn(AppPrefs.MOUSE_TARGET_LOCAL, AppPrefs.MOUSE_TARGET_EXTERNAL),
            onSelect = { AppPrefs.setMouseTarget(ctx, it) },
        )
        val betaPeripheral by io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.state.collectAsState()
        val daemonStatus by bridge.statusFlow.collectAsState()
        LaunchedEffect(daemonStatus.connected, betaPeripheral.enabled, betaPeripheral.transitioning, betaPeripheral.recovery) {
            if (daemonStatus.connected) {
                io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.refreshStatus()
                while (betaPeripheral.enabled || betaPeripheral.transitioning > 0 || betaPeripheral.recovery > 0) {
                    kotlinx.coroutines.delay(1500L)
                    io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.refreshStatus()
                }
            }
        }
        OpalSwitchRow(
            title = dexCopy(isZh, "Định tuyến ngoại vi gốc (Beta)", "原生外设路由（Beta）", "Native Peripheral Routing (Beta)"),
            subtitle = when {
                betaPeripheral.recovery > 0 -> dexCopy(isZh, "Còn liên kết ngoại vi chưa khôi phục, hãy khởi động lại nhân xử lý", "存在未确认恢复的外设关联，请重启引擎或重新开关实验功能", "Unverified restoration; restart the engine or retry the experiment.")
                betaPeripheral.failed -> dexCopy(isZh, "Hệ thống không thể liên kết hoặc khôi phục, hãy khởi động lại nhân xử lý", "系统未能完成绑定或恢复，请检查系统支持或重启引擎", "Binding or restoration failed. Check system support or restart the engine.")
                betaPeripheral.transitioning > 0 -> dexCopy(isZh, "Đang chuyển liên kết · Đã xác nhận ${betaPeripheral.bound}", "正在切换或解除关联 · 已验证 ${betaPeripheral.bound} 个", "Changing associations · ${betaPeripheral.bound} verified")
                betaPeripheral.enabled -> dexCopy(isZh, "Đã khóa ${betaPeripheral.bound} thiết bị · Lỗi/chờ ${betaPeripheral.unsupported}", "已验证锁定 ${betaPeripheral.bound} 个 · 失败或待重试 ${betaPeripheral.unsupported} 个", "${betaPeripheral.bound} verified · ${betaPeripheral.unsupported} failed or retrying")
                else -> dexCopy(isZh, "Để Android nhận diện ngoại vi và gán trực tiếp; tự nhả khi thoát Bàn làm việc", "由系统识别外设并尝试原生绑定；退出桌面时解除关联，重启引擎后默认关闭", "Let Android identify peripherals and try native associations. Released on exit; off after restart.")
            },
            checked = betaPeripheral.enabled,
            enabled = daemonStatus.connected && !betaPeripheral.pending,
            onCheckedChange = { io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.setEnabled(it) },
        )
        if (betaPeripheral.enabled) {
            val targets = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Điện thoại / Mặc định", "Màn hình rời")
                isZh -> listOf("本机 / 系统默认", "外接桌面")
                else -> listOf("Host / System", "External")
            }
            OpalText(text = dexCopy(isZh, "Màn hình đích cho bút cảm ứng", "数位笔目标屏", "Pen Target"), fontSize = 12.5.sp)
            OpalSegmentedRow(options = targets, selectedIndex = if (betaPeripheral.penExternal) 1 else 0,
                onSelect = { if (!betaPeripheral.pending) io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.setRouting(it == 1, betaPeripheral.touchExternal) })
            OpalText(text = dexCopy(isZh, "Màn hình đích cho cảm ứng", "触控屏目标屏", "Touchscreen Target"), fontSize = 12.5.sp)
            OpalSegmentedRow(options = targets, selectedIndex = if (betaPeripheral.touchExternal) 1 else 0,
                onSelect = { if (!betaPeripheral.pending) io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.setRouting(betaPeripheral.penExternal, it == 1) })
            OpalText(text = dexCopy(isZh, "Bàn phím giữ nguyên định tuyến; tay cầm đi theo cửa sổ tiêu điểm; thiết bị HID gộp ưu tiên màn hình của bút.", "键盘沿用原有路由，手柄跟随焦点；同一复合 HID 接口无法拆分，优先使用数位笔目标屏。", "Keyboard routing is unchanged; gamepads follow focus. A composite HID interface uses one target, prioritizing the pen."), fontSize = 11.5.sp, color = OpalPalette.TextSecondary)
        }
        val navigationPrefs by remember(ctx) { io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.observe(ctx) }.collectAsState()
        OpalSwitchRow(
            title = dexCopy(isZh, "Cử chỉ điều hướng màn hình rời (Beta)", "外接屏导航手势（Beta）", "External Navigation Gestures (Beta)"),
            subtitle = dexCopy(isZh, "Mặc định tắt. Vuốt cạnh trái/phải để quay lại, vuốt đáy lên để về màn hình chính, giữ để mở Tổng quan.", "默认关闭。左右边缘内滑返回，底部上滑回桌面，上滑停留打开任务总览，底部横滑切换窗口。", "Off by default. Swipe in to go back, up for desktop, hold for overview, sideways to switch windows."),
            checked = navigationPrefs.externalNavigationGestures,
            onCheckedChange = { enabled -> io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.update(ctx) { it.copy(externalNavigationGestures = enabled) } },
        )
        if (navigationPrefs.externalNavigationGestures) {
            var edgeDraft by remember { mutableStateOf<Float?>(null) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OpalText(text = dexCopy(isZh, "Độ rộng vùng vuốt cạnh", "边缘触发宽度", "Edge Gesture Width"), fontSize = 12.5.sp)
                Spacer(Modifier.weight(1f))
                OpalText(text = "${(edgeDraft ?: navigationPrefs.externalNavigationEdgeDp.toFloat()).toInt()} dp",
                    fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
            }
            OpalGlassSlider(
                value = navigationPrefs.externalNavigationEdgeDp.toFloat(),
                valueRange = 4f..24f,
                onDraft = { edgeDraft = it },
                onCommit = { width -> io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.update(ctx) {
                    it.copy(externalNavigationEdgeDp = kotlin.math.round(width).toInt())
                } },
                modifier = Modifier.fillMaxWidth(),
            )
            OpalText(text = dexCopy(isZh, "Vùng nhỏ ít tốn diện tích hơn nhưng khó vuốt hơn. Mặc định 8 dp.", "宽度越小，留白越少，但更难从边缘触发。默认 8 dp；顶部不额外留白。", "Narrower rails save space but are harder to trigger. Default 8 dp; no extra top margin."),
                fontSize = 11.5.sp, color = OpalPalette.TextSecondary)
            OpalButton(label = dexCopy(isZh, "Đặt lại độ rộng", "恢复默认宽度", "Reset Width"), compact = true, filled = false,
                onClick = { io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.update(ctx) { it.copy(externalNavigationEdgeDp = 8) } })
            OpalSwitchRow(
                title = dexCopy(isZh, "Vuốt xuống 4 ngón thoát toàn màn hình", "四指下滑退出全屏", "Four-finger Swipe Down to Exit Fullscreen"),
                subtitle = dexCopy(isZh, "Chỉ áp dụng trong cửa sổ toàn màn hình, thu về cửa sổ mà không đóng ứng dụng.", "仅在全屏窗口内生效，恢复原窗口，不关闭应用。可能与应用自己的四指手势冲突，默认关闭。", "Only in fullscreen; restores the window without closing the app. May conflict with app four-finger gestures. Off by default."),
                checked = navigationPrefs.externalFourFingerExit,
                onCheckedChange = { enabled -> io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.update(ctx) { it.copy(externalFourFingerExit = enabled) } },
            )
        }
        var showInputDiagnostics by remember { mutableStateOf(false) }
        DexSettingsActionRow(
            title = dexCopy(isZh, "Chẩn đoán thiết bị ngoại vi", "外接设备诊断", "Peripheral Diagnostics"),
            subtitle = dexCopy(isZh, "Thiết bị · ID · Nguồn nhập · Màn hình · Trạng thái", "设备 · ID · 系统输入源 · 关联显示器 · 绑定状态", "Device · ID · Android source · Display · Binding state"),
            actionLabel = if (showInputDiagnostics) dexCopy(isZh, "Thu gọn", "收起", "Hide") else dexCopy(isZh, "Xem", "查看", "View"),
            filled = false,
            onClick = {
                showInputDiagnostics = !showInputDiagnostics
                if (showInputDiagnostics) io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.refreshStatus(includeDiagnostics = true)
            },
        )
        if (showInputDiagnostics) {
            LaunchedEffect(daemonStatus.connected) {
                while (daemonStatus.connected) {
                    io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.refreshStatus(includeDiagnostics = true)
                    kotlinx.coroutines.delay(2000L)
                }
            }
            OpalText(text = betaPeripheral.diagnostics.trim().ifEmpty {
                dexCopy(isZh, "Chưa có thiết bị ngoại vi nào đọc được", "暂无可读取的外接设备", "No readable external peripherals")
            }, fontSize = 11.5.sp, color = OpalPalette.TextSecondary)
            OpalText(text = dexCopy(isZh, "Nếu màn hình rời bị lớp hiển thị khác che phủ, hãy tắt ứng dụng đó trước khi quét lại.", "若外接屏被其他显示引擎遮挡，请先关闭其他引擎，再重新扫描外接显示器。", "If another display engine covers the external screen, stop it before rescanning."), fontSize = 11.5.sp, color = OpalPalette.TextSecondary)
            DexSettingsActionRow(
                title = dexCopy(isZh, "Quét lại màn hình rời", "重新扫描外接屏", "Rescan External Display"),
                subtitle = dexCopy(isZh, "Không chiếm quyền lớp hiển thị ứng dụng khác", "不抢占其他应用渲染层", "Does not seize other apps' render layers"),
                actionLabel = dexCopy(isZh, "Quét", "扫描", "Rescan"),
                filled = false,
                onClick = { io.github.lengsukq.opaldesk.BridgeService.requestExternalDisplayRescan(0L) },
            )
        }
        OpalSwitchRow(
            title = dexCopy(isZh, "Phím tắt toàn cục", "全局快捷键", "Global Shortcuts"),
            subtitle = "",
            checked = globalShortcuts,
            onCheckedChange = { AppPrefs.setGlobalShortcutsEnabled(ctx, it) },
        )
    }
}

@Composable
internal fun DexWindowsSettingsSection(
    bridge: BridgeClient,
    uiState: io.github.lengsukq.opaldesk.compositor.WorkspaceUiState,
    isZh: Boolean,
) {
    val ctx = LocalContext.current
    val status by bridge.statusFlow.collectAsState()
    val profileState by ProfileConfigStore.stateFlow.collectAsState()
    val sortByUsage by AppPrefs.sortAppsByUsageFlow.collectAsState()
    val showGuideIcon by AppPrefs.showDesktopGuideIconFlow.collectAsState()
    val swapHeaderButtons by AppPrefs.swapWindowHeaderButtonsFlow.collectAsState()

    val working = profileState.workingConfig
    val effectiveQuota = status.maxVdCount.takeIf { it > 0 } ?: working.maxVdCount
    val scene by bridge.sceneFlow.collectAsState()

    // 1. Multitasking & Layout Memory
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Cửa sổ & Đa nhiệm", "窗口与多任务", "Windows & Multitasking"),
    ) {
        OpalText(dexCopy(isZh, "Kích thước cửa sổ mặc định", "默认应用窗口尺寸", "Default App Window Size"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Dọc", "Máy tính bảng", "Máy tính")
                isZh -> listOf("竖屏", "平板", "桌面")
                else -> listOf("Portrait", "Tablet", "Desktop")
            },
            selectedIndex = status.defaultWindowPreset,
            disabledIndices = if (status.connected && !status.restartRequired) emptySet() else setOf(0, 1, 2),
            onSelect = { bridge.updateDefaultWindowPresetAsync(it) },
        )
        OpalText(
            dexCopy(isZh, "Dọc 9:16 · Máy tính bảng 4:3 · Máy tính 16:10. Áp dụng cho ứng dụng chưa có vị trí đã nhớ.", "竖屏 9:16 · 平板 4:3 · 桌面 16:10。仅用于没有窗口记忆的新应用，已记住的位置和大小优先。", "Portrait 9:16 · Tablet 4:3 · Desktop 16:10. Applies to apps without saved bounds; remembered size and position take priority."),
            fontSize = 11.sp, color = OpalPalette.TextSecondary,
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Theo hướng xoay của ứng dụng", "跟随应用方向请求", "Follow App Orientation"),
            subtitle = dexCopy(isZh, "Tự đổi khung cửa sổ nổi khi ứng dụng yêu cầu ngang/dọc; ưu tiên thao tác chỉnh tay.", "应用请求横竖屏时自动调整浮动窗口；手动调整优先，不改变长期窗口记忆。", "Adapt floating windows to app orientation requests; manual changes take priority and saved bounds stay intact."),
            checked = status.followAppOrientation,
            enabled = status.connected && !status.restartRequired,
            onCheckedChange = { bridge.updateFollowAppOrientationAsync(it) },
        )
        DexSettingsDivider()
        OpalText(
            dexCopy(isZh, "Nhớ cửa sổ: tự động lưu vị trí, kích cỡ và trạng thái của từng ứng dụng.", "窗口记忆：自动保存单个应用的位置、大小和窗口模式。", "Remember App Window: automatically saves each app's position, size and window mode."),
            fontSize = 11.sp, color = OpalPalette.TextSecondary,
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Điều phối tác vụ", "台前调度", "Stage Manager"),
            subtitle = dexCopy(isZh, "Chuyển nhanh nhóm cửa sổ ở cạnh trái; cũng có thể bật trong Trung tâm điều khiển", "在桌面侧边切换任务组；也可在控制中心快速开启", "Switch groups from desktop thumbnails; also available in Control Center"),
            checked = uiState.stageRequested,
            enabled = status.connected && !uiState.stage.busy,
            onCheckedChange = { if (status.connected && !uiState.stage.busy) uiState.stageRequested = it },
        )
        val stagePrefs by remember(ctx) { io.github.lengsukq.opaldesk.prefs.StageModePrefs.observe(ctx) }.collectAsState(initial = io.github.lengsukq.opaldesk.prefs.StageModePrefs.current(ctx))
        val bars = io.github.lengsukq.opaldesk.prefs.StageBarVisibility.entries
        OpalText(dexCopy(isZh, "Điều phối tác vụ · Thanh trạng thái trên", "台前调度 · 顶部菜单栏", "Stage Manager · Menu bar"), fontSize = 12.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(options = when {
            OpalLocalePolicy.isVietnamese(ctx) -> listOf("Theo bàn làm việc", "Hiện", "Ẩn")
            isZh -> listOf("跟随桌面", "显示", "隐藏")
            else -> listOf("Follow", "Show", "Hide")
        }, selectedIndex = stagePrefs.top.ordinal.coerceIn(0, 2), onSelect = { i -> io.github.lengsukq.opaldesk.prefs.StageModePrefs.update(ctx) { it.copy(top = bars[i]) } })
        OpalText(dexCopy(isZh, "Điều phối tác vụ · Thanh ứng dụng", "台前调度 · Dock 栏", "Stage Manager · Dock"), fontSize = 12.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(options = when {
            OpalLocalePolicy.isVietnamese(ctx) -> listOf("Tự ẩn", "Luôn hiện")
            isZh -> listOf("自动隐藏", "始终显示")
            else -> listOf("Auto-hide", "Always show")
        }, selectedIndex = if (stagePrefs.dock == io.github.lengsukq.opaldesk.prefs.StageBarVisibility.SHOW) 1 else 0,
            onSelect = { i -> io.github.lengsukq.opaldesk.prefs.StageModePrefs.update(ctx) { it.copy(dock = if (i == 1) io.github.lengsukq.opaldesk.prefs.StageBarVisibility.SHOW else io.github.lengsukq.opaldesk.prefs.StageBarVisibility.AUTO_HIDE) } })
        OpalSwitchRow(title = dexCopy(isZh, "Tự ẩn dải nhóm tác vụ", "自动隐藏任务组缩略图", "Auto-hide recent groups"),
            subtitle = dexCopy(isZh, "Mở rộng vùng làm việc, chạm cạnh trái để hiện nhóm tác vụ", "扩大工作区，触碰左侧边缘显示任务组", "Expand the workspace and reveal groups at the left edge"),
            checked = stagePrefs.autoHideRail, onCheckedChange = { enabled -> io.github.lengsukq.opaldesk.prefs.StageModePrefs.update(ctx) { it.copy(autoHideRail = enabled) } })
        DexSettingsDivider()
        OpalSwitchRow(
            title = dexCopy(isZh, "Đảo nút tiêu đề trái/phải", "互换窗口左右按钮", "Swap Window Header Buttons"),
            subtitle = "",
            checked = swapHeaderButtons,
            onCheckedChange = { AppPrefs.setSwapWindowHeaderButtons(ctx, it) },
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Giữ bố cục cửa sổ khi thoát", "退出时记住窗口布局", "Keep Layout on Exit"),
            subtitle = dexCopy(isZh, "Lưu toàn bộ bố cục Bàn làm việc; kích thước từng cửa sổ luôn được nhớ tự động.", "保存整套桌面布局；单个应用窗口大小和位置会自动记忆。", "Save the whole desktop layout; individual app size and position are remembered automatically."),
            checked = working.keepLayoutOnExit,
            onCheckedChange = { ProfileConfigStore.setWorkingKeepLayoutOnExit(it) },
        )
        DexSettingsDivider()
        OpalText(text = dexCopy(isZh, "Hạn mức cửa sổ hoạt động đồng thời (VirtualDisplay)", "并发活跃窗口配额 (VirtualDisplay)", "Active Window Pool Quota"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val quotaOptions = listOf(4, 6, 8, 10)
        val quotaIdx = quotaOptions.indexOf(effectiveQuota).let { if (it >= 0) it else 1 }
        OpalSegmentedRow(
            options = quotaOptions.map { dexCopy(isZh, "$it cửa sổ", "$it 窗口", "$it Wins") },
            selectedIndex = quotaIdx,
            onSelect = { idx ->
                val nextQuota = quotaOptions[idx]
                ProfileConfigStore.setWorkingMaxVdCount(nextQuota)
                bridge.updateCompositorConfigAsync(maxVdCount = nextQuota)
            },
        )
        OpalText(text = dexCopy(isZh, "Điều phối tài nguyên thông minh", "智能资源调度", "Smart resource management"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Tự động", "Hiệu năng", "Tiết kiệm RAM")
                isZh -> listOf("自动", "性能优先", "省内存")
                else -> listOf("Auto", "Performance", "Memory")
            },
            selectedIndex = scene.resourceMode,
            onSelect = { mode -> if (status.connected) bridge.updateCompositorConfigAsync(resourceMode = mode) },
        )
        val pressureLabel = when {
            OpalLocalePolicy.isVietnamese(ctx) -> listOf("Dư dả", "Hơi cao", "Căng thẳng")[scene.memoryPressure]
            isZh -> listOf("充足", "偏紧", "紧张")[scene.memoryPressure]
            else -> listOf("Normal", "Elevated", "High")[scene.memoryPressure]
        }
        OpalText(text = dexCopy(isZh, "Bộ nhớ · $pressureLabel    Đang chạy ${scene.activeVdCount} / ${scene.softVdBudget} (ngưỡng mềm)", "内存 · $pressureLabel    活跃窗口 ${scene.activeVdCount} / ${scene.softVdBudget}（软预算）", "Memory · $pressureLabel    Active ${scene.activeVdCount} / ${scene.softVdBudget} (soft budget)"),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        val sleeping = scene.windows.count { it.isMinimized && it.displayId <= 0 || it.isHibernated }
        OpalText(dexCopy(isZh, "Ngủ sâu $sleeping · Đã thu hồi ${scene.reclaimedCount} · Khôi phục ${scene.quotaRecoveryCount}", "深度休眠 $sleeping · 已回收 ${scene.reclaimedCount} 次 · 配额恢复 ${scene.quotaRecoveryCount} 次", "Sleeping $sleeping · Reclaimed ${scene.reclaimedCount} · Quota recovery ${scene.quotaRecoveryCount}"),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        if (scene.resourceProtected) OpalText(dexCopy(isZh, "Đang có tác vụ media/quan trọng, tạm dừng thu hồi thêm", "重要业务运行中，已暂停额外回收", "Active media/session protected; extra reclamation paused"),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        OpalText(text = dexCopy(isZh, "Chỉ thu hồi cửa sổ thu nhỏ lâu; chế độ Hiệu năng sẽ tắt ngưỡng mềm.", "仅对长时间最小化的窗口进行额外回收；性能优先关闭软预算。", "Extra reclamation applies only to long-minimized windows. Performance disables the soft budget."),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        OpalText(text = dexCopy(isZh, "Chế độ nhập chuột", "鼠标输入模式", "Mouse Input Mode"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Chuột gốc", "Tương thích chạm")
                isZh -> listOf("原生鼠标", "触摸兼容")
                else -> listOf("Native Mouse", "Touch Compatibility")
            },
            selectedIndex = if (status.mouseTouchCompatibility) 1 else 0,
            disabledIndices = if (status.connected && !status.restartRequired) emptySet() else setOf(0, 1),
            onSelect = { bridge.updateMouseTouchCompatibilityAsync(it == 1) },
        )
        OpalText(text = dexCopy(isZh, "Mặc định giữ sự kiện nút chuột gốc; đổi sang giả lập chạm nếu ứng dụng đặc thù không nhận click.", "默认保留真实鼠标按键事件；特殊应用可切换为左键模拟触摸。UHID 保留原有兼容行为。", "Native mouse button events by default; switch to touch emulation for specific apps. UHID keeps its compatibility behavior."),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        OpalText(text = dexCopy(isZh, "Hậu phương nhập liệu cửa sổ", "窗口输入注入后端", "Window Input Backend"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val backendIdx = when (if (status.connected) status.inputBackendMode else working.inputBackendMode) {
            BridgeProtocol.InputBackend.SYSTEM -> 1
            BridgeProtocol.InputBackend.UHID -> 2
            else -> 0
        }
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Tự động", "Hệ thống", "UHID")
                isZh -> listOf("智能自动", "系统直通", "UHID 虚拟外设")
                else -> listOf("Auto", "System", "UHID")
            },
            selectedIndex = backendIdx,
            onSelect = { idx ->
                val mode = when (idx) {
                    1 -> BridgeProtocol.InputBackend.SYSTEM
                    2 -> BridgeProtocol.InputBackend.UHID
                    else -> BridgeProtocol.InputBackend.AUTO
                }
                ProfileConfigStore.setWorkingInputBackendMode(mode)
                bridge.updateCompositorConfigAsync(inputBackendMode = mode)
            },
        )
    }

    // 2. App Drawer & Quick Maintenance
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Bàn làm việc & Bảo trì", "桌面与维护", "Desktop & Maintenance"),
    ) {
        OpalSwitchRow(
            title = dexCopy(isZh, "Sắp xếp ứng dụng theo tần suất dùng", "按常用频率排序应用", "Sort Apps by Usage"),
            subtitle = "",
            checked = sortByUsage,
            onCheckedChange = { AppPrefs.setSortAppsByUsage(ctx, it) },
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Hiện biểu tượng Hướng dẫn trên Bàn làm việc", "显示桌面使用指南图标", "Show Guide Icon"),
            subtitle = "",
            checked = showGuideIcon,
            onCheckedChange = { AppPrefs.setDesktopGuideIconVisible(ctx, it) },
        )
        if (status.connected) {
            DexSettingsDivider()
            DexSettingsActionRow(
                title = dexCopy(isZh, "Đóng tất cả cửa sổ", "关闭全部窗口", "Close All Windows"),
                subtitle = dexCopy(isZh, "${status.windowCount} đang mở", "${status.windowCount} 个运行中", "${status.windowCount} open"),
                actionLabel = dexCopy(isZh, "Đóng hết", "全部关闭", "Close All"),
                accent = OpalPalette.AccentAmber,
                onClick = { bridge.closeAllWindowsAsync(removeTasks = false) },
            )
        }
    }
}

@Composable
internal fun DexSystemDiagSettingsSection(
    bridge: BridgeClient,
    isZh: Boolean,
    onOpenFaq: () -> Unit,
    onUploadLogs: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val status by bridge.statusFlow.collectAsState()
    var autoShizuku by remember { mutableStateOf(AppPrefs.isAutoShizukuEnabled(ctx)) }
    var autoRoot by remember { mutableStateOf(AppPrefs.isAutoRootEnabled(ctx)) }

    // 1. Shizuku / Daemon Runtime Status
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Nhân xử lý & Kích hoạt", "引擎与激活", "Engine & Activation"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OpalStatusBadge(
                label = if (status.connected) {
                    dexCopy(isZh, "Nhân xử lý đang chạy", "引擎运行中", "Engine Running")
                } else {
                    dexCopy(isZh, "Dịch vụ nền ngoại tuyến", "守护进程离线", "Daemon Offline")
                },
                color = if (status.connected) OpalPalette.AccentEmerald else OpalPalette.AccentAmber,
            )
            OpalButton(
                label = dexCopy(isZh, "Làm mới", "刷新", "Refresh"),
                compact = true,
                filled = false,
                accent = OpalPalette.AccentCyan,
                onClick = {
                    Thread({
                        bridge.refreshStatus()
                        bridge.refreshRemoteStatus()
                    }, "DexSettingsStatusRefresh").start()
                },
            )
        }
        OpalText(text = status.localizedPrivilegeSummary(ctx), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        OpalText(
            text = if (status.connected) {
                val base = "${status.canvasWidth}×${status.canvasHeight} · ${status.canvasDpi}dpi · VD ${status.activeVdCount}/${status.maxVdCount}"
                "$base · ${status.localizedInjectBackendLabel(ctx)}"
            } else {
                dexCopy(isZh, "Hãy mở Bảng điều khiển để kích hoạt nhân xử lý", "请前往控制台激活引擎", "Activate engine from Console")
            },
            fontSize = 11.5.sp,
            color = OpalPalette.TextSecondary,
        )
        DexSettingsDivider()
        OpalSwitchRow(
            title = dexCopy(isZh, "Tự kích hoạt qua Shizuku khi khởi động", "启动时自动通过 Shizuku 激活", "Auto-activate via Shizuku"),
            subtitle = "",
            checked = autoShizuku,
            onCheckedChange = { enabled ->
                autoShizuku = enabled
                AppPrefs.setAutoShizukuEnabled(ctx, enabled)
            },
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Tự thử kích hoạt qua Root khi khởi động", "启动时自动尝试 Root 激活", "Auto-activate via Root"),
            subtitle = "",
            checked = autoRoot,
            onCheckedChange = { enabled ->
                autoRoot = enabled
                AppPrefs.setAutoRootEnabled(ctx, enabled)
            },
        )
    }

    // Keep the negotiated protocol with engine diagnostics; application details live under About.
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Chẩn đoán & Trợ giúp", "诊断与帮助", "Diagnostics & Help"),
    ) {
        DexSettingsActionRow(
            title = dexCopy(isZh, "Tải lên nhật ký chẩn đoán", "上传诊断日志", "Upload Logs"),
            subtitle = "",
            actionLabel = dexCopy(isZh, "Tải lên", "上传", "Upload"),
            filled = true,
            accent = OpalPalette.AccentBlue,
            onClick = {
                onDismiss()
                onUploadLogs()
            },
        )
        DexSettingsDivider()
        DexSettingsActionRow(
            title = dexCopy(isZh, "Câu hỏi thường gặp (FAQ)", "常见问题 FAQ", "FAQ"),
            subtitle = "",
            actionLabel = dexCopy(isZh, "Mở", "查看", "Open"),
            accent = OpalPalette.AccentEmerald,
            onClick = {
                onDismiss()
                onOpenFaq()
            },
        )
        DexSettingsDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OpalText(text = dexCopy(isZh, "Phiên bản giao thức", "协议版本", "Protocol version"), fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            OpalStatusBadge(label = "v${status.protocolVersion.takeIf { it > 0 } ?: BridgeProtocol.PROTOCOL_VERSION}", color = OpalPalette.AccentCyan)
        }
    }
}
