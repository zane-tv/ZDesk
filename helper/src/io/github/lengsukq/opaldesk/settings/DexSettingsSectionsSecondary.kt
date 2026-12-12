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
        title = dexCopy("Âm thanh đầu ra & Truyền màn hình", "Audio Output"),
    ) {
        HostAudioPreferenceSelector()
        DexSettingsDivider()
        OpalText(
            text = dexCopy("Chế độ tách luồng âm thanh", "Cast Audio Routing Mode"),
            fontSize = 12.5.sp,
            color = OpalPalette.TextSecondary,
        )
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Tắt tiếng máy", "Tách theo ứng dụng")
            } else {
                listOf("Mute Host on Cast", "Split by App")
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
                            dexCopy("Đã chuyển sang tắt tiếng điện thoại khi truyền (toàn bộ sang máy nhận)", "Host muted during cast (all audio to receiver)")
                        } else {
                            dexCopy("Đã chuyển sang tách âm thanh theo từng ứng dụng", "Switched to per-app split audio")
                        },
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
        DexSettingsDivider()
        OpalSwitchRow(
            title = dexCopy("Nhận micro từ máy tính", "Remote Microphone"),
            subtitle = "",
            checked = remoteMicEnabled,
            onCheckedChange = { enabled ->
                bridge.setRemoteMediaConfigAsync(ctx, enabled, effectiveCamera)
            },
        )
        OpalSwitchRow(
            title = dexCopy("Camera ảo từ máy tính", "Remote Camera"),
            subtitle = if (canUseRootCamera) "" else dexCopy("Cần bật Tăng cường Root", "Requires Root enhancement"),
            checked = effectiveCamera,
            onCheckedChange = { enabled ->
                if (enabled && !canUseRootCamera) {
                    Toast.makeText(
                        ctx,
                        dexCopy("Cần bật chế độ Tăng cường Root để dùng camera ảo", "Root enhancement required for virtual camera"),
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
        title = dexCopy("Quyền Thông báo & Đa phương tiện", "Notification Access"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OpalStatusBadge(
                    label = if (notifAccessGranted) {
                        dexCopy("Đã cấp quyền truy cập thông báo", "Notification Access Granted")
                    } else {
                        dexCopy("Chưa cấp quyền thông báo", "Notification Access Needed")
                    },
                    color = if (notifAccessGranted) OpalPalette.AccentEmerald else OpalPalette.AccentAmber,
                )
                OpalText(
                    text = if (notifAccessGranted) {
                        dexCopy("Điều khiển phát nhạc và đồng bộ thông báo đang hoạt động", "Media session controls and notification sync are active")
                    } else {
                        dexCopy("Nhấn nút bên cạnh để mở cài đặt hệ thống và bật quyền cho ZDesk", "Tap to grant Notification Access for ZDesk in system settings")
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
                    label = if (notifAccessGranted) dexCopy("Quản lý", "Manage") else dexCopy("Cấp quyền", "Grant Now"),
                    compact = true,
                    filled = !notifAccessGranted,
                    accent = if (notifAccessGranted) OpalPalette.AccentEmerald else OpalPalette.AccentBlue,
                    onClick = { OpalNotificationStore.openNotificationAccessSettings(ctx) },
                )
                OpalButton(
                    label = dexCopy("Làm mới", "Refresh"),
                    compact = true,
                    filled = false,
                    accent = OpalPalette.AccentCyan,
                    onClick = { OpalNotificationStore.refreshAccessState(ctx) },
                )
            }
        }
    }
    val desktopTheme by androidx.compose.runtime.remember(ctx) { io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.observe(ctx) }.collectAsState()
    DexSettingsGroupCard(title = dexCopy("Cử chỉ cảm ứng Bàn làm việc", "Desktop touch gestures"),
        subtitle = dexCopy("Chỉ hiệu lực ở vùng trống Bàn làm việc, không chặn cử chỉ trong ứng dụng", "Works on empty desktop space without intercepting app gestures")) {
        OpalSwitchRow(title = dexCopy("Bật cử chỉ đa điểm", "Enable multi-touch gestures"),
            subtitle = dexCopy("3 ngón vuốt lên: Tổng quan · Vuốt ngang: Đổi nhóm tác vụ · Chụm: Hiện màn hình chính", "Three fingers: up for overview, sideways for stages, pinch for desktop"),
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
        title = dexCopy("Bộ gõ (IME)", "Input Method"),
    ) {
        OpalText(
            text = dexCopy("Vị trí hiện bàn phím ảo", "Keyboard Display Location"),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = OpalPalette.TextPrimary,
        )
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Tự động", "Trong cửa sổ", "Màn hình máy")
            } else {
                listOf("Auto", "In Window", "Phone Screen")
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
            text = if (OpalLocalePolicy.isVietnamese(ctx)) {
                when (dexImeDisplayMode) {
                    BridgeProtocol.DexImeDisplayMode.ALWAYS_LOCAL ->
                        "Luôn hiện bộ gõ hệ thống ngay trong cửa sổ ứng dụng trên Bàn làm việc và màn hình rời"
                    BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST ->
                        "Luôn chuyển bàn phím ảo về màn hình điện thoại (tiện khi gõ cùng Bàn di chuột)"
                    else ->
                        "Tự động: hiện bộ gõ trong cửa sổ khi dùng màn hình rời/bàn phím cứng, về máy khi chạm cảm ứng và dùng bộ gõ máy nhận khi truyền màn hình"
                }
            } else {
                when (dexImeDisplayMode) {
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
        val displayChoices = listOf("" to dexCopy("Tự động", "Auto")) +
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
        title = dexCopy("Thiết bị ngoại vi & Phím tắt", "External Input & Shortcuts"),
    ) {
        DexSettingsActionRow(
            title = dexCopy("Ánh xạ phím & chuột", "Key & Mouse Bindings"),
            subtitle = dexCopy("${inputBindings.size} quy tắc", "${inputBindings.size} rules"),
            actionLabel = dexCopy("Sửa", "Edit"),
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
            OpalText(text = dexCopy("Độ nhạy Bàn di chuột ảo", "Virtual Trackpad Speed"), fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
        OpalText(text = dexCopy("Màn hình mặc định cho chuột rời", "Default Mouse Target"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Màn hình máy", "Màn hình rời")
            } else {
                listOf("Host Screen", "External Display")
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
            title = dexCopy("Định tuyến ngoại vi gốc (Beta)", "Native Peripheral Routing (Beta)"),
            subtitle = when {
                betaPeripheral.recovery > 0 -> dexCopy("Còn liên kết ngoại vi chưa khôi phục, hãy khởi động lại nhân xử lý", "Unverified restoration; restart the engine or retry the experiment.")
                betaPeripheral.failed -> dexCopy("Hệ thống không thể liên kết hoặc khôi phục, hãy khởi động lại nhân xử lý", "Binding or restoration failed. Check system support or restart the engine.")
                betaPeripheral.transitioning > 0 -> dexCopy("Đang chuyển liên kết · Đã xác nhận ${betaPeripheral.bound}", "Changing associations · ${betaPeripheral.bound} verified")
                betaPeripheral.enabled -> dexCopy("Đã khóa ${betaPeripheral.bound} thiết bị · Lỗi/chờ ${betaPeripheral.unsupported}", "${betaPeripheral.bound} verified · ${betaPeripheral.unsupported} failed or retrying")
                else -> dexCopy("Để Android nhận diện ngoại vi và gán trực tiếp; tự nhả khi thoát Bàn làm việc", "Let Android identify peripherals and try native associations. Released on exit; off after restart.")
            },
            checked = betaPeripheral.enabled,
            enabled = daemonStatus.connected && !betaPeripheral.pending,
            onCheckedChange = { io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.setEnabled(it) },
        )
        if (betaPeripheral.enabled) {
            val targets = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Máy / Mặc định", "Màn hình rời")
            } else {
                listOf("Host / System", "External")
            }
            OpalText(text = dexCopy("Màn hình đích cho bút cảm ứng", "Pen Target"), fontSize = 12.5.sp)
            OpalSegmentedRow(options = targets, selectedIndex = if (betaPeripheral.penExternal) 1 else 0,
                onSelect = { if (!betaPeripheral.pending) io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.setRouting(it == 1, betaPeripheral.touchExternal) })
            OpalText(text = dexCopy("Màn hình đích cho cảm ứng", "Touchscreen Target"), fontSize = 12.5.sp)
            OpalSegmentedRow(options = targets, selectedIndex = if (betaPeripheral.touchExternal) 1 else 0,
                onSelect = { if (!betaPeripheral.pending) io.github.lengsukq.opaldesk.input.BetaPeripheralLockClient.setRouting(betaPeripheral.penExternal, it == 1) })
            OpalText(text = dexCopy("Bàn phím giữ nguyên định tuyến; tay cầm đi theo cửa sổ tiêu điểm; thiết bị HID gộp ưu tiên màn hình của bút.", "Keyboard routing is unchanged; gamepads follow focus. A composite HID interface uses one target, prioritizing the pen."), fontSize = 11.5.sp, color = OpalPalette.TextSecondary)
        }
        val navigationPrefs by remember(ctx) { io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.observe(ctx) }.collectAsState()
        OpalSwitchRow(
            title = dexCopy("Cử chỉ điều hướng màn hình rời (Beta)", "External Navigation Gestures (Beta)"),
            subtitle = dexCopy("Mặc định tắt. Vuốt cạnh trái/phải để quay lại, vuốt đáy lên để về màn hình chính, giữ để mở Tổng quan.", "Off by default. Swipe in to go back, up for desktop, hold for overview, sideways to switch windows."),
            checked = navigationPrefs.externalNavigationGestures,
            onCheckedChange = { enabled -> io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.update(ctx) { it.copy(externalNavigationGestures = enabled) } },
        )
        if (navigationPrefs.externalNavigationGestures) {
            var edgeDraft by remember { mutableStateOf<Float?>(null) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OpalText(text = dexCopy("Độ rộng vùng vuốt cạnh", "Edge Gesture Width"), fontSize = 12.5.sp)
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
            OpalText(text = dexCopy("Vùng nhỏ ít tốn diện tích hơn nhưng khó vuốt hơn. Mặc định 8 dp.", "Narrower rails save space but are harder to trigger. Default 8 dp; no extra top margin."),
                fontSize = 11.5.sp, color = OpalPalette.TextSecondary)
            OpalButton(label = dexCopy("Đặt lại độ rộng", "Reset Width"), compact = true, filled = false,
                onClick = { io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.update(ctx) { it.copy(externalNavigationEdgeDp = 8) } })
            OpalSwitchRow(
                title = dexCopy("Vuốt xuống 4 ngón thoát toàn màn hình", "Four-finger Swipe Down to Exit Fullscreen"),
                subtitle = dexCopy("Chỉ áp dụng trong cửa sổ toàn màn hình, thu về cửa sổ mà không đóng ứng dụng.", "Only in fullscreen; restores the window without closing the app. May conflict with app four-finger gestures. Off by default."),
                checked = navigationPrefs.externalFourFingerExit,
                onCheckedChange = { enabled -> io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs.update(ctx) { it.copy(externalFourFingerExit = enabled) } },
            )
        }
        var showInputDiagnostics by remember { mutableStateOf(false) }
        DexSettingsActionRow(
            title = dexCopy("Chẩn đoán thiết bị ngoại vi", "Peripheral Diagnostics"),
            subtitle = dexCopy("Thiết bị · ID · Nguồn nhập · Màn hình · Trạng thái", "Device · ID · Android source · Display · Binding state"),
            actionLabel = if (showInputDiagnostics) dexCopy("Thu gọn", "Hide") else dexCopy("Xem", "View"),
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
                dexCopy("Chưa có thiết bị ngoại vi nào đọc được", "No readable external peripherals")
            }, fontSize = 11.5.sp, color = OpalPalette.TextSecondary)
            OpalText(text = dexCopy("Nếu màn hình rời bị lớp hiển thị khác che phủ, hãy tắt ứng dụng đó trước khi quét lại.", "If another display engine covers the external screen, stop it before rescanning."), fontSize = 11.5.sp, color = OpalPalette.TextSecondary)
            DexSettingsActionRow(
                title = dexCopy("Quét lại màn hình rời", "Rescan External Display"),
                subtitle = dexCopy("Không chiếm quyền lớp hiển thị ứng dụng khác", "Does not seize other apps' render layers"),
                actionLabel = dexCopy("Quét", "Rescan"),
                filled = false,
                onClick = { io.github.lengsukq.opaldesk.BridgeService.requestExternalDisplayRescan(0L) },
            )
        }
        OpalSwitchRow(
            title = dexCopy("Phím tắt toàn cục", "Global Shortcuts"),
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
        title = dexCopy("Cửa sổ & Đa nhiệm", "Windows & Multitasking"),
    ) {
        OpalText(dexCopy("Kích thước cửa sổ mặc định", "Default App Window Size"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Dọc", "Máy bảng", "Máy tính")
            } else {
                listOf("Portrait", "Tablet", "Desktop")
            },
            selectedIndex = status.defaultWindowPreset,
            disabledIndices = if (status.connected && !status.restartRequired) emptySet() else setOf(0, 1, 2),
            onSelect = { bridge.updateDefaultWindowPresetAsync(it) },
        )
        OpalText(
            dexCopy("Dọc 9:16 · Máy tính bảng 4:3 · Máy tính 16:10. Áp dụng cho ứng dụng chưa có vị trí đã nhớ.", "Portrait 9:16 · Tablet 4:3 · Desktop 16:10. Applies to apps without saved bounds; remembered size and position take priority."),
            fontSize = 11.sp, color = OpalPalette.TextSecondary,
        )
        OpalSwitchRow(
            title = dexCopy("Theo hướng xoay của ứng dụng", "Follow App Orientation"),
            subtitle = dexCopy("Tự đổi khung cửa sổ nổi khi ứng dụng yêu cầu ngang/dọc; ưu tiên thao tác chỉnh tay.", "Adapt floating windows to app orientation requests; manual changes take priority and saved bounds stay intact."),
            checked = status.followAppOrientation,
            enabled = status.connected && !status.restartRequired,
            onCheckedChange = { bridge.updateFollowAppOrientationAsync(it) },
        )
        DexSettingsDivider()
        OpalText(
            dexCopy("Nhớ cửa sổ: tự động lưu vị trí, kích cỡ và trạng thái của từng ứng dụng.", "Remember App Window: automatically saves each app's position, size and window mode."),
            fontSize = 11.sp, color = OpalPalette.TextSecondary,
        )
        OpalSwitchRow(
            title = dexCopy("Điều phối tác vụ", "Stage Manager"),
            subtitle = dexCopy("Chuyển nhanh nhóm cửa sổ ở cạnh trái; cũng có thể bật trong Trung tâm điều khiển", "Switch groups from desktop thumbnails; also available in Control Center"),
            checked = uiState.stageRequested,
            enabled = status.connected && !uiState.stage.busy,
            onCheckedChange = { if (status.connected && !uiState.stage.busy) uiState.stageRequested = it },
        )
        val stagePrefs by remember(ctx) { io.github.lengsukq.opaldesk.prefs.StageModePrefs.observe(ctx) }.collectAsState(initial = io.github.lengsukq.opaldesk.prefs.StageModePrefs.current(ctx))
        val bars = io.github.lengsukq.opaldesk.prefs.StageBarVisibility.entries
        OpalText(dexCopy("Điều phối tác vụ · Thanh trạng thái trên", "Stage Manager · Menu bar"), fontSize = 12.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(options = if (OpalLocalePolicy.isVietnamese(ctx)) {
            listOf("Theo bàn việc", "Hiện", "Ẩn")
        } else {
            listOf("Follow", "Show", "Hide")
        }, selectedIndex = stagePrefs.top.ordinal.coerceIn(0, 2), onSelect = { i -> io.github.lengsukq.opaldesk.prefs.StageModePrefs.update(ctx) { it.copy(top = bars[i]) } })
        OpalText(dexCopy("Điều phối tác vụ · Thanh ứng dụng", "Stage Manager · Dock"), fontSize = 12.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(options = if (OpalLocalePolicy.isVietnamese(ctx)) {
            listOf("Tự ẩn", "Luôn hiện")
        } else {
            listOf("Auto-hide", "Always show")
        }, selectedIndex = if (stagePrefs.dock == io.github.lengsukq.opaldesk.prefs.StageBarVisibility.SHOW) 1 else 0,
            onSelect = { i -> io.github.lengsukq.opaldesk.prefs.StageModePrefs.update(ctx) { it.copy(dock = if (i == 1) io.github.lengsukq.opaldesk.prefs.StageBarVisibility.SHOW else io.github.lengsukq.opaldesk.prefs.StageBarVisibility.AUTO_HIDE) } })
        OpalSwitchRow(title = dexCopy("Tự ẩn dải nhóm tác vụ", "Auto-hide recent groups"),
            subtitle = dexCopy("Mở rộng vùng làm việc, chạm cạnh trái để hiện nhóm tác vụ", "Expand the workspace and reveal groups at the left edge"),
            checked = stagePrefs.autoHideRail, onCheckedChange = { enabled -> io.github.lengsukq.opaldesk.prefs.StageModePrefs.update(ctx) { it.copy(autoHideRail = enabled) } })
        DexSettingsDivider()
        OpalSwitchRow(
            title = dexCopy("Đảo nút tiêu đề trái/phải", "Swap Window Header Buttons"),
            subtitle = "",
            checked = swapHeaderButtons,
            onCheckedChange = { AppPrefs.setSwapWindowHeaderButtons(ctx, it) },
        )
        OpalSwitchRow(
            title = dexCopy("Giữ bố cục cửa sổ khi thoát", "Keep Layout on Exit"),
            subtitle = dexCopy("Lưu toàn bộ bố cục Bàn làm việc; kích thước từng cửa sổ luôn được nhớ tự động.", "Save the whole desktop layout; individual app size and position are remembered automatically."),
            checked = working.keepLayoutOnExit,
            onCheckedChange = { ProfileConfigStore.setWorkingKeepLayoutOnExit(it) },
        )
        DexSettingsDivider()
        OpalText(text = dexCopy("Hạn mức cửa sổ hoạt động đồng thời (VirtualDisplay)", "Active Window Pool Quota"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val quotaOptions = listOf(4, 6, 8, 10)
        val quotaIdx = quotaOptions.indexOf(effectiveQuota).let { if (it >= 0) it else 1 }
        OpalSegmentedRow(
            options = quotaOptions.map { dexCopy("$it cửa sổ", "$it Wins") },
            selectedIndex = quotaIdx,
            onSelect = { idx ->
                val nextQuota = quotaOptions[idx]
                ProfileConfigStore.setWorkingMaxVdCount(nextQuota)
                bridge.updateCompositorConfigAsync(maxVdCount = nextQuota)
            },
        )
        OpalText(text = dexCopy("Điều phối tài nguyên thông minh", "Smart resource management"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Tự động", "Hiệu năng", "Tiết kiệm")
            } else {
                listOf("Auto", "Performance", "Memory")
            },
            selectedIndex = scene.resourceMode,
            onSelect = { mode -> if (status.connected) bridge.updateCompositorConfigAsync(resourceMode = mode) },
        )
        val pressureLabel = if (OpalLocalePolicy.isVietnamese(ctx)) {
            listOf("Dư dả", "Hơi cao", "Căng thẳng")[scene.memoryPressure]
        } else {
            listOf("Normal", "Elevated", "High")[scene.memoryPressure]
        }
        OpalText(text = dexCopy("Bộ nhớ · $pressureLabel    Đang chạy ${scene.activeVdCount} / ${scene.softVdBudget} (ngưỡng mềm)", "Memory · $pressureLabel    Active ${scene.activeVdCount} / ${scene.softVdBudget} (soft budget)"),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        val sleeping = scene.windows.count { it.isMinimized && it.displayId <= 0 || it.isHibernated }
        OpalText(dexCopy("Ngủ sâu $sleeping · Đã thu hồi ${scene.reclaimedCount} · Khôi phục ${scene.quotaRecoveryCount}", "Sleeping $sleeping · Reclaimed ${scene.reclaimedCount} · Quota recovery ${scene.quotaRecoveryCount}"),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        if (scene.resourceProtected) OpalText(dexCopy("Đang có tác vụ media/quan trọng, tạm dừng thu hồi thêm", "Active media/session protected; extra reclamation paused"),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        OpalText(text = dexCopy("Chỉ thu hồi cửa sổ thu nhỏ lâu; chế độ Hiệu năng sẽ tắt ngưỡng mềm.", "Extra reclamation applies only to long-minimized windows. Performance disables the soft budget."),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        OpalText(text = dexCopy("Chế độ nhập chuột", "Mouse Input Mode"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Chuột gốc", "Tương thích chạm")
            } else {
                listOf("Native Mouse", "Touch Compatibility")
            },
            selectedIndex = if (status.mouseTouchCompatibility) 1 else 0,
            disabledIndices = if (status.connected && !status.restartRequired) emptySet() else setOf(0, 1),
            onSelect = { bridge.updateMouseTouchCompatibilityAsync(it == 1) },
        )
        OpalText(text = dexCopy("Mặc định giữ sự kiện nút chuột gốc; đổi sang giả lập chạm nếu ứng dụng đặc thù không nhận click.", "Native mouse button events by default; switch to touch emulation for specific apps. UHID keeps its compatibility behavior."),
            fontSize = 11.sp, color = OpalPalette.TextSecondary)
        OpalText(text = dexCopy("Hậu phương nhập liệu cửa sổ", "Window Input Backend"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val backendIdx = when (if (status.connected) status.inputBackendMode else working.inputBackendMode) {
            BridgeProtocol.InputBackend.SYSTEM -> 1
            BridgeProtocol.InputBackend.UHID -> 2
            else -> 0
        }
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Tự động", "Hệ thống", "UHID")
            } else {
                listOf("Auto", "System", "UHID")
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
        title = dexCopy("Bàn làm việc & Bảo trì", "Desktop & Maintenance"),
    ) {
        OpalSwitchRow(
            title = dexCopy("Sắp xếp ứng dụng theo tần suất dùng", "Sort Apps by Usage"),
            subtitle = "",
            checked = sortByUsage,
            onCheckedChange = { AppPrefs.setSortAppsByUsage(ctx, it) },
        )
        OpalSwitchRow(
            title = dexCopy("Hiện biểu tượng Hướng dẫn trên Bàn làm việc", "Show Guide Icon"),
            subtitle = "",
            checked = showGuideIcon,
            onCheckedChange = { AppPrefs.setDesktopGuideIconVisible(ctx, it) },
        )
        if (status.connected) {
            DexSettingsDivider()
            DexSettingsActionRow(
                title = dexCopy("Đóng tất cả cửa sổ", "Close All Windows"),
                subtitle = dexCopy("${status.windowCount} đang mở", "${status.windowCount} open"),
                actionLabel = dexCopy("Đóng hết", "Close All"),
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
        title = dexCopy("Nhân xử lý & Kích hoạt", "Engine & Activation"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OpalStatusBadge(
                label = if (status.connected) {
                    dexCopy("Nhân xử lý đang chạy", "Engine Running")
                } else {
                    dexCopy("Dịch vụ nền ngoại tuyến", "Daemon Offline")
                },
                color = if (status.connected) OpalPalette.AccentEmerald else OpalPalette.AccentAmber,
            )
            OpalButton(
                label = dexCopy("Làm mới", "Refresh"),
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
                dexCopy("Hãy mở Bảng điều khiển để kích hoạt nhân xử lý", "Activate engine from Console")
            },
            fontSize = 11.5.sp,
            color = OpalPalette.TextSecondary,
        )
        DexSettingsDivider()
        OpalSwitchRow(
            title = dexCopy("Tự kích hoạt qua Shizuku khi khởi động", "Auto-activate via Shizuku"),
            subtitle = "",
            checked = autoShizuku,
            onCheckedChange = { enabled ->
                autoShizuku = enabled
                AppPrefs.setAutoShizukuEnabled(ctx, enabled)
            },
        )
        OpalSwitchRow(
            title = dexCopy("Tự thử kích hoạt qua Root khi khởi động", "Auto-activate via Root"),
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
        title = dexCopy("Chẩn đoán & Trợ giúp", "Diagnostics & Help"),
    ) {
        DexSettingsActionRow(
            title = dexCopy("Tải lên nhật ký chẩn đoán", "Upload Logs"),
            subtitle = "",
            actionLabel = dexCopy("Tải lên", "Upload"),
            filled = true,
            accent = OpalPalette.AccentBlue,
            onClick = {
                onDismiss()
                onUploadLogs()
            },
        )
        DexSettingsDivider()
        DexSettingsActionRow(
            title = dexCopy("Câu hỏi thường gặp (FAQ)", "FAQ"),
            subtitle = "",
            actionLabel = dexCopy("Mở", "Open"),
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
            OpalText(text = dexCopy("Phiên bản giao thức", "Protocol version"), fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            OpalStatusBadge(label = "v${status.protocolVersion.takeIf { it > 0 } ?: BridgeProtocol.PROTOCOL_VERSION}", color = OpalPalette.AccentCyan)
        }
    }
}
