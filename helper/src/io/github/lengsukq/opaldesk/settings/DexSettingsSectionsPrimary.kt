package io.github.lengsukq.opaldesk.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.BridgeClient
import io.github.lengsukq.opaldesk.compositor.WorkspaceUiState
import io.github.lengsukq.opaldesk.compositor.DockAppearancePolicy
import io.github.lengsukq.opaldesk.ui.OpalNumericControl
import io.github.lengsukq.opaldesk.external.SlotResolutionPolicy
import io.github.lengsukq.opaldesk.prefs.AppPrefs
import androidx.compose.ui.res.stringResource
import io.github.lengsukq.opaldesk.R
import io.github.lengsukq.opaldesk.prefs.DockCustomizationStore
import io.github.lengsukq.opaldesk.prefs.DockGlassStyle
import io.github.lengsukq.opaldesk.prefs.DockPosition
import io.github.lengsukq.opaldesk.prefs.DockSizePreset
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.prefs.ProfileConfigStore
import io.github.lengsukq.opaldesk.protocol.BridgeProtocol
import io.github.lengsukq.opaldesk.ui.CastAudioQualitySetting
import io.github.lengsukq.opaldesk.ui.CastBlackoutModeSetting
import io.github.lengsukq.opaldesk.ui.OpalButton
import io.github.lengsukq.opaldesk.ui.OpalGlassSlider
import io.github.lengsukq.opaldesk.ui.OpalPalette
import io.github.lengsukq.opaldesk.ui.OpalSegmentedRow
import io.github.lengsukq.opaldesk.ui.OpalStatusBadge
import io.github.lengsukq.opaldesk.ui.OpalSwitchRow
import io.github.lengsukq.opaldesk.ui.OpalText
import kotlin.math.roundToInt

@Composable
internal fun DexAppearanceSettingsSection(
    bridge: BridgeClient,
    uiState: WorkspaceUiState,
    isZh: Boolean,
    onPickCustomWallpaper: () -> Unit,
    onOpenWidgetStore: () -> Unit,
    onToggleWidgetEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val languagePref by AppPrefs.languagePrefFlow.collectAsState()
    val profileState by ProfileConfigStore.stateFlow.collectAsState()
    val scene by bridge.sceneFlow.collectAsState()

    DexThemeWallpaperSection(isZh, onPickCustomWallpaper)

    // 2. Desktop Profile Slots (Slot 0..4)
    DexSettingsGroupCard(
        title = dexCopy("Hồ sơ cấu hình (1–5)", "Profile Slots (1–5)"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            profileState.slots.forEach { slot ->
                val active = slot.id == profileState.activeSlotId
                DexSettingsInlineChip(
                    label = "${slot.id + 1}",
                    selected = active,
                    onClick = {
                        bridge.switchProfileSlotAndApplyDisplayAsync(ctx, slot.id) { loaded ->
                            val slotName = ProfileConfigStore.localizedSlotName(loaded)
                            Toast.makeText(
                                ctx,
                                dexCopy(
                                    "Đã chuyển sang Hồ sơ ${loaded.id + 1} · $slotName",
                                    "Switched to Slot ${loaded.id + 1} · $slotName",
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val activeSlot = profileState.activeSavedSlot
        val activeSlotName = ProfileConfigStore.localizedSlotName(activeSlot)
        val slotResBadge = SlotResolutionPolicy.formatSlotResolutionBadge(
            activeSlot,
            isZh,
            compact = true,
            languageTag = OpalLocalePolicy.currentEffectiveTag(ctx),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OpalText(
                    text = dexCopy(
                        "Hồ sơ hiện tại: ${activeSlot.id + 1} · $activeSlotName",
                        "Active Slot: ${activeSlot.id + 1} · $activeSlotName",
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                OpalText(
                    text = if (profileState.hasUnsavedChanges) {
                        dexCopy(
                            "$slotResBadge · Có thay đổi chưa lưu",
                            "$slotResBadge · Unsaved live tweaks",
                        )
                    } else {
                        dexCopy(
                            "$slotResBadge · Đã lưu ${activeSlot.savedLayout.size} cửa sổ",
                            "$slotResBadge · ${activeSlot.savedLayout.size} saved windows",
                        )
                    },
                    fontSize = 11.5.sp,
                    color = if (profileState.hasUnsavedChanges) OpalPalette.AccentAmber else OpalPalette.TextSecondary,
                )
            }
            OpalButton(
                label = dexCopy("Lưu hồ sơ", "Save Slot"),
                compact = true,
                filled = profileState.hasUnsavedChanges,
                enabled = !uiState.stage.busy,
                onClick = {
                    ProfileConfigStore.saveWorkingToSlot(
                        ctx = ctx,
                        targetSlotId = profileState.activeSlotId,
                        scene = scene,
                        saveCurrentLayout = true,
                        stageSnapshot = io.github.lengsukq.opaldesk.compositor.captureStageSlot(uiState, scene, ctx),
                    )
                    Toast.makeText(
                        ctx,
                        dexCopy(
                            "Đã lưu vào Hồ sơ ${profileState.activeSlotId + 1}",
                            "Saved to Slot ${profileState.activeSlotId + 1}",
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
        }
        val savedStage = activeSlot.stageWorkspace
        if (savedStage?.enabled == true) {
            OpalText(
                dexCopy(
                    "Điều phối tác vụ · Đã lưu ${savedStage.groups.size} nhóm / ${savedStage.windowCount} ứng dụng",
                    "Stage · ${savedStage.groups.size} saved groups / ${savedStage.windowCount} apps",
                ),
                color = OpalPalette.TextSecondary, fontSize = 12.sp,
            )
        }
        OpalSwitchRow(
            title = stringResource(R.string.slot_auto_restore_title),
            subtitle = stringResource(R.string.slot_auto_restore_sub),
            checked = profileState.workingConfig.autoRestoreLayout,
            onCheckedChange = { ProfileConfigStore.setWorkingAutoRestoreLayout(it) },
        )
        if (!savedStage?.groups.isNullOrEmpty()) {
            OpalButton(
                label = dexCopy("Khôi phục không gian Điều phối", "Restore saved Stage"),
                compact = true, enabled = !uiState.stage.busy, filled = false,
                onClick = { ProfileConfigStore.requestStageRestore(activeSlot.id) },
            )
        }
        OpalSwitchRow(
            title = dexCopy("Tự chọn hồ sơ theo màn hình", "Auto-match slot by display"),
            subtitle = "",
            checked = profileState.autoMatchTargetSlot,
            onCheckedChange = { ProfileConfigStore.setAutoMatchTargetSlot(ctx, it) },
        )
    }

    // 3. Desktop Widgets & Quick Actions
    DexSettingsGroupCard(
        title = dexCopy("Tiện ích Bàn làm việc", "Desktop Widgets"),
    ) {
        DexSettingsActionRow(
            title = dexCopy("Kho tiện ích", "Widget Store"),
            subtitle = "",
            actionLabel = dexCopy("Mở", "Open"),
            filled = true,
            onClick = {
                onDismiss()
                onOpenWidgetStore()
            },
        )
        DexSettingsDivider()
        DexSettingsActionRow(
            title = dexCopy("Sửa Bàn làm việc", "Edit Desktop"),
            subtitle = "",
            actionLabel = if (uiState.isWidgetEditMode) {
                dexCopy("Xong", "Done")
            } else {
                dexCopy("Chỉnh sửa", "Edit")
            },
            accent = if (uiState.isWidgetEditMode) OpalPalette.AccentEmerald else OpalPalette.AccentCyan,
            onClick = {
                onDismiss()
                onToggleWidgetEdit()
            },
        )
    }

    // 4. App Language
    DexSettingsGroupCard(
        title = stringResource(R.string.lang_section_title),
    ) {
        val langOptions = listOf(
            OpalLocalePolicy.LANG_SYSTEM,
            OpalLocalePolicy.LANG_VI,
            OpalLocalePolicy.LANG_EN,
            OpalLocalePolicy.LANG_ZH_CN,
        )
        val selectedIdx = langOptions.indexOf(OpalLocalePolicy.normalizeLanguagePref(languagePref)).coerceAtLeast(0)
        OpalSegmentedRow(
            options = listOf(
                stringResource(R.string.lang_option_system),
                stringResource(R.string.lang_option_vi),
                stringResource(R.string.lang_option_en),
                stringResource(R.string.lang_option_zh_cn),
            ),
            selectedIndex = selectedIdx,
            onSelect = { idx ->
                val chosen = langOptions.getOrElse(idx) { OpalLocalePolicy.LANG_SYSTEM }
                if (chosen != OpalLocalePolicy.normalizeLanguagePref(languagePref)) {
                    OpalLocalePolicy.applyRuntimeLocale(ctx, chosen)
                }
            },
        )
    }
}

@Composable
internal fun DexDockSettingsSection(isZh: Boolean) {
    val ctx = LocalContext.current
    val config by DockCustomizationStore.observe(ctx).collectAsState()
    val dockVisible by AppPrefs.dockVisibleFlow.collectAsState()
    val topBarVisible by AppPrefs.topBarVisibleFlow.collectAsState()
    val canChangePosition = DockCustomizationStore.canChangePosition(dockVisible, config.orbMode)
    val effectivePos = DockCustomizationStore.resolveEffectivePosition(config.position, config.orbMode, topBarVisible)
    val disabledPositionIndices = if (canChangePosition && topBarVisible) {
        setOf(DockPosition.entries.indexOf(DockPosition.TOP))
    } else {
        emptySet()
    }

    // 1. Live Miniature Preview (Top Bar + Dock / Orb)
    DexDockLivePreviewCard(config = config, topBarVisible = topBarVisible, isZh = isZh)

    // 1.2 Single visibility entry in the layout editor.
    DexBarLayoutEditor(isZh)
    DexTopBarAppearanceSettings(isZh)

    // 1.5 Dock Enable & 4-Edge Position
    DexSettingsGroupCard(
        title = dexCopy("Vị trí Thanh ứng dụng", "Dock Position"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OpalText(
                text = dexCopy("Cạnh neo", "Dock Edge"),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (canChangePosition) OpalPalette.TextSecondary else OpalPalette.TextMuted,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            if (!canChangePosition) {
                OpalStatusBadge(
                    label = if (!dockVisible) {
                        dexCopy("Bật ở mục Bố cục", "Enable Dock in Layout & toolbars")
                    } else {
                        dexCopy("Đang dùng Nút nổi", "Orb mode active")
                    },
                    color = OpalPalette.AccentAmber,
                )
            } else if (topBarVisible) {
                OpalStatusBadge(
                    label = dexCopy("Thanh trên đang bật", "Top disabled with Top Bar"),
                    color = OpalPalette.AccentAmber,
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().alpha(if (canChangePosition) 1f else 0.42f)) {
            OpalSegmentedRow(
                options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                    listOf("Dưới", "Trên", "Trái", "Phải")
                } else {
                    listOf("Bottom", "Top", "Left", "Right")
                },
                selectedIndex = DockPosition.entries.indexOf(effectivePos).coerceAtLeast(0),
                disabledIndices = disabledPositionIndices,
                onDisabledSelect = {
                    Toast.makeText(
                        ctx,
                        dexCopy(
                            "Thanh trạng thái trên đang bật — hãy tắt để đặt Thanh ứng dụng ở cạnh trên",
                            "Top Bar is active — turn it off to place Dock at Top",
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onSelect = { idx ->
                    if (!canChangePosition) return@OpalSegmentedRow
                    val pos = DockPosition.entries.getOrElse(idx) { DockPosition.BOTTOM }
                    if (!DockCustomizationStore.setPositionIfAllowed(ctx, pos, topBarVisible)) {
                        Toast.makeText(
                            ctx,
                            dexCopy(
                                "Thanh trạng thái trên đang bật — hãy tắt để đặt Thanh ứng dụng ở cạnh trên",
                                "Top Bar is active — turn it off to place Dock at Top",
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
        }
    }

    // Place daily controls before optional Orb customization.
    DexSettingsGroupCard(
        title = dexCopy("Kích cỡ & Kiểu dáng", "Size & Style"),
    ) {
        OpalText(
            text = dexCopy("Kích cỡ Thanh ứng dụng", "Dock Size"),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = OpalPalette.TextSecondary,
        )
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Gọn", "Chuẩn", "Lớn")
            } else {
                listOf("Compact", "Standard", "Large")
            },
            selectedIndex = DockSizePreset.entries.indexOf(config.sizePreset),
            onSelect = { idx ->
                val preset = DockSizePreset.entries.getOrElse(idx) { DockSizePreset.STANDARD }
                DockCustomizationStore.selectSizePreset(ctx, preset)
            },
        )
        val dockScale by AppPrefs.dockScaleFlow.collectAsState()
        val effectiveScale = DockAppearancePolicy.effectiveScale(dockScale, config.sizePreset)
        OpalNumericControl(
            value = effectiveScale,
            range = DockAppearancePolicy.MIN_SCALE..DockAppearancePolicy.MAX_SCALE,
            defaultValue = DockAppearancePolicy.DEFAULT_SCALE, suffix = "%", displayFactor = 100f, decimals = 1,
            onCommit = { DockCustomizationStore.setCustomScale(ctx, it) },
        )
        Spacer(Modifier.height(4.dp))
        OpalText(
            text = dexCopy("Chất liệu kính mờ", "Glass Finish"),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = OpalPalette.TextSecondary,
        )
        DockFinishPreview(config, isZh) { style ->
            DockCustomizationStore.update(ctx) { it.copy(glassStyle = style) }
            AppPrefs.setDockOpacity(ctx, config.copy(glassStyle = style).toDockOpacity())
        }
        OpalSwitchRow(
            title = dexCopy("Kiểu thanh nổi bo tròn", "Floating Pill Style"),
            subtitle = "",
            checked = config.floatingStyle,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(floatingStyle = enabled) }
            },
        )
    }

    DexSettingsGroupCard(
        title = dexCopy("Hành vi Thanh ứng dụng", "Dock Behavior"),
    ) {
        OpalSwitchRow(
            title = dexCopy("Tự ẩn Thanh ứng dụng", "Auto-hide Dock"),
            subtitle = "",
            checked = config.autoHide,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(autoHide = enabled) }
            },
        )
        if (config.autoHide) {
            DexSettingsDivider()
            val delaySec = config.clampedAutoHideDelaySec()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OpalText(
                    text = dexCopy("Độ trễ tự ẩn (2–10 giây)", "Auto-hide Delay (2–10s)"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                OpalStatusBadge(label = "${delaySec}s", color = OpalPalette.AccentBlue)
            }
            io.github.lengsukq.opaldesk.ui.OpalNumericControl(
                value = delaySec.toFloat(),
                range = io.github.lengsukq.opaldesk.compositor.DockAppearancePolicy.MIN_AUTO_HIDE_DELAY_SEC.toFloat()..
                    io.github.lengsukq.opaldesk.compositor.DockAppearancePolicy.MAX_AUTO_HIDE_DELAY_SEC.toFloat(),
                defaultValue = 3f, suffix = " s", step = 1f,
                onCommit = { next -> DockCustomizationStore.update(ctx) { it.copy(autoHideDelaySec = next.roundToInt()) } },
            )
        }
        DexSettingsDivider()
        // Keep the existing settings search target even though the controls now live under behavior.
        OpalText(
            text = dexCopy("Thành phần hiển thị", "Dock Elements"),
            fontSize = 12.5.sp, color = OpalPalette.TextSecondary,
        )
        OpalSwitchRow(
            title = dexCopy("Hiện ứng dụng đang mở", "Show Running Apps"),
            subtitle = "",
            checked = config.showRunningApps,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(showRunningApps = enabled) }
            },
        )
        OpalSwitchRow(
            title = dexCopy("Hiện chấm báo đang chạy", "Show Running Dots"),
            subtitle = "",
            checked = config.showRunningDots,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(showRunningDots = enabled) }
            },
        )
    }
    // 2. Floating Orb Mode dedicated frosted glass card
    DexSettingsGroupCard(
        title = dexCopy("Chế độ Nút nổi", "Floating Orb"),
    ) {
        OpalSwitchRow(
            title = dexCopy("Bật chế độ Nút nổi", "Enable Floating Orb"),
            subtitle = "",
            checked = config.orbMode,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(orbMode = enabled) }
            },
        )
        DexSettingsDivider()
        val orbOpacity = config.clampedOrbOpacity()
        val opacityPct = (orbOpacity * 100f).roundToInt().coerceIn(25, 100)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OpalText(
                text = dexCopy("Độ đậm Nút nổi", "Orb Opacity"),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
            )
            OpalStatusBadge(label = "$opacityPct%", color = OpalPalette.AccentBlue)
        }
        io.github.lengsukq.opaldesk.ui.OpalNumericControl(
            value = orbOpacity, range = .25f..1f, defaultValue = .86f, suffix = "%", displayFactor = 100f, decimals = 1,
            onCommit = { next -> DockCustomizationStore.update(ctx) { it.copy(orbOpacity = next) } },
        )
        OpalSwitchRow(
            title = dexCopy("Tự bám cạnh màn hình", "Auto-snap to edge"),
            subtitle = "",
            checked = config.orbSnapToEdge,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(orbSnapToEdge = enabled) }
            },
        )
        OpalSwitchRow(
            title = dexCopy("Tự mở khi rê con trỏ", "Expand on pointer hover"),
            subtitle = "",
            checked = config.orbHoverExpand,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(orbHoverExpand = enabled) }
            },
        )
        OpalSwitchRow(
            title = dexCopy("Làm mờ khi chờ", "Dim when idle"),
            subtitle = "",
            checked = config.orbIdleDim,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(orbIdleDim = enabled) }
            },
        )
    }

    DexSettingsGroupCard(
        title = dexCopy("Khôi phục Thanh ứng dụng", "Restore Dock Settings"),
    ) {
        var confirmReset by remember { mutableStateOf(false) }
        if (!confirmReset) {
            DexSettingsActionRow(
                title = dexCopy("Đặt lại Thanh ứng dụng mặc định", "Reset Default Dock"),
                subtitle = dexCopy("Sẽ thay thế bố cục và kiểu dáng Thanh ứng dụng hiện tại.", "Replaces your current Dock layout and appearance."),
                actionLabel = dexCopy("Đặt lại…", "Reset…"),
                accent = OpalPalette.AccentAmber,
                onClick = { confirmReset = true },
            )
        } else {
            OpalText(
                text = dexCopy("Xác nhận khôi phục Thanh ứng dụng về mặc định?", "Replace the current Dock configuration with its defaults?"),
                color = OpalPalette.TextSecondary,
                fontSize = 13.sp,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OpalButton(
                    label = stringResource(android.R.string.cancel),
                    filled = false, compact = true, modifier = Modifier.weight(1f),
                    onClick = { confirmReset = false },
                )
                OpalButton(
                    label = dexCopy("Đặt lại", "Reset Dock"),
                    accent = OpalPalette.AccentAmber, compact = true, modifier = Modifier.weight(1f),
                    onClick = {
                        confirmReset = false
                        DockCustomizationStore.reset(ctx)
                        AppPrefs.resetDockAppearance(ctx)
                        io.github.lengsukq.opaldesk.bar.BarLayoutStore.reset(ctx, io.github.lengsukq.opaldesk.bar.BarKind.DOCK)
                        Toast.makeText(ctx, dexCopy("Đã khôi phục Thanh ứng dụng mặc định", "Dock settings reset to defaults"), Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
    }
}

@Composable
internal fun DexDisplayCastSettingsSection(bridge: BridgeClient, isZh: Boolean) {
    val ctx = LocalContext.current
    val status by bridge.statusFlow.collectAsState()
    val remoteStatus by bridge.remoteStatusFlow.collectAsState()
    val profileState by ProfileConfigStore.stateFlow.collectAsState()
    val activeSlot = profileState.activeSavedSlot
    val activeSlotName = ProfileConfigStore.localizedSlotName(activeSlot)
    val isLocalSlot = activeSlot.isLocalOnlySlot
    val projectionMode by AppPrefs.externalProjectionModeFlow.collectAsState()
    val native1To1 = !isLocalSlot && activeSlot.externalNative1To1
    val autoCustomRes = !isLocalSlot && activeSlot.autoCustomResolutionEnabled
    val slotCustomRes = activeSlot.effectiveCustomResolution
    val autoBlackout by AppPrefs.autoBlackoutOnCastFlow.collectAsState()
    val autoTrackpad by AppPrefs.autoShowPhoneTrackpadFlow.collectAsState()
    val autoEnterDex by AppPrefs.autoEnterDexFlow.collectAsState()
    val castBitrateKbps by AppPrefs.castBitrateKbpsFlow.collectAsState()

    val curFps = if (status.connected) status.targetFps else profileState.workingConfig.targetFps
    val curDpiPct = if (status.connected) status.windowDpiScalePct else profileState.workingConfig.windowDpiScalePct
    val curGlobalDpi = if (status.connected) status.globalCustomDpi else profileState.workingConfig.globalCustomDpi

    DesktopScaleSettings(isZh)
    // 1. Clarity, DPI & Frame Rate
    DexSettingsGroupCard(
        title = dexCopy("Độ phân giải, DPI & Tần số quét", "Display & DPI"),
    ) {
        OpalText(text = dexCopy("Tần số khung hình mục tiêu (FPS)", "Target FPS"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val fpsValues = listOf(0, 60, 90, 120)
        val fpsIdx = fpsValues.indexOf(curFps).let { if (it >= 0) it else 0 }
        OpalSegmentedRow(
            options = listOf(dexCopy("Tự động", "Auto"), "60Hz", "90Hz", "120Hz"),
            selectedIndex = fpsIdx,
            onSelect = { idx -> bridge.updateDisplayPrefsAsync(fpsValues[idx], curDpiPct, status.windowSupersampleMode) },
        )

        OpalText(text = dexCopy("Tỉ lệ DPI nội dung cửa sổ", "Window DPI Scale"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        io.github.lengsukq.opaldesk.ui.OpalNumericControl(
            value = curDpiPct.toFloat(),
            range = io.github.lengsukq.opaldesk.input.DisplayTuningBounds.MIN_DPI_SCALE_PERCENT.toFloat()..
                io.github.lengsukq.opaldesk.input.DisplayTuningBounds.MAX_DPI_SCALE_PERCENT.toFloat(),
            defaultValue = 100f, suffix = "%", step = 1f,
            onCommit = { bridge.updateDisplayPrefsAsync(curFps, it.roundToInt(), status.windowSupersampleMode) },
        )

        OpalText(text = dexCopy("DPI tùy chỉnh toàn cục", "Global Custom DPI"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Tự động", "Tùy chỉnh")
            } else {
                listOf("Auto", "Custom")
            },
            selectedIndex = if (curGlobalDpi > 0) 1 else 0,
            onSelect = { idx -> bridge.setGlobalCustomDpiAsync(ctx, if (idx == 0) 0 else curGlobalDpi.takeIf { it > 0 } ?: 240) },
        )
        if (curGlobalDpi > 0) io.github.lengsukq.opaldesk.ui.OpalNumericControl(
            value = curGlobalDpi.toFloat(), range = ProfileConfigStore.MIN_DPI.toFloat()..ProfileConfigStore.MAX_DPI.toFloat(),
            defaultValue = 240f, suffix = " DPI", step = 1f,
            onCommit = { bridge.setGlobalCustomDpiAsync(ctx, it.roundToInt()) },
        )

        OpalText(text = dexCopy("Độ sắc nét kết xuất cửa sổ", "Window Clarity"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val ssIdx = status.windowSupersampleMode.coerceIn(BridgeProtocol.WindowSupersample.COMPAT, BridgeProtocol.WindowSupersample.NATIVE_1X)
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Tương thích", "Cân bằng", "Gốc 1:1")
            } else {
                listOf("Compat", "Balanced", "Native 1x")
            },
            selectedIndex = ssIdx,
            onSelect = { idx -> bridge.updateDisplayPrefsAsync(curFps, curDpiPct, idx) },
        )

        DexSettingsDivider()
        OpalSegmentedRow(
            options = if (OpalLocalePolicy.isVietnamese(ctx)) {
                listOf("Tự động (Màn rời)", "Trình chiếu rời")
            } else {
                listOf("Auto External", "Presentation")
            },
            selectedIndex = projectionMode.coerceIn(AppPrefs.PROJECTION_MODE_AUTO, AppPrefs.PROJECTION_MODE_PRESENTATION),
            onSelect = { AppPrefs.setExternalProjectionMode(ctx, it) },
        )
        io.github.lengsukq.opaldesk.ui.WiredStabilityCompatibilitySetting()
        io.github.lengsukq.opaldesk.ui.WiredDisplayRotationOptions()
        OpalSwitchRow(
            title = dexCopy("Xuất nguyên bản 1:1 màn hình rời", "External Native 1:1"),
            subtitle = dexCopy("Lưu theo Hồ sơ ${activeSlot.id + 1} ($activeSlotName)", "Bound to Slot ${activeSlot.id + 1} ($activeSlotName)"),
            checked = native1To1,
            onCheckedChange = { enabled ->
                if (isLocalSlot) {
                    Toast.makeText(
                        ctx,
                        dexCopy("Hồ sơ 1 luôn dùng màn hình máy, hãy chọn Hồ sơ 2–5", "Slot 1 keeps device native; select Slots 2–5"),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    ProfileConfigStore.persistSlotResolutionConfig(
                        ctx = ctx,
                        slotId = activeSlot.id,
                        externalNative1To1 = enabled,
                    )
                }
            },
        )
        OpalSwitchRow(
            title = dexCopy("Tự áp dụng độ phân giải tùy chỉnh", "Auto-apply Custom Resolution"),
            subtitle = if (isLocalSlot) {
                dexCopy("Hồ sơ màn hình máy không ghi đè màn hình chính", "Local slot keeps device native")
            } else {
                val resText = slotCustomRes.localizedDisplayText(OpalLocalePolicy.currentEffectiveTag(ctx))
                dexCopy("Hồ sơ ${activeSlot.id + 1} · $resText", "Slot ${activeSlot.id + 1} · $resText")
            },
            checked = autoCustomRes,
            onCheckedChange = { enabled ->
                if (isLocalSlot) {
                    Toast.makeText(
                        ctx,
                        dexCopy("Hồ sơ 1 luôn dùng màn hình máy, hãy chọn Hồ sơ 2–5", "Slot 1 keeps device native; select Slots 2–5"),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    val initSpec = if (enabled && activeSlot.customResolution == null) slotCustomRes else null
                    ProfileConfigStore.persistSlotResolutionConfig(
                        ctx = ctx,
                        slotId = activeSlot.id,
                        customResolution = initSpec,
                        autoCustomResolutionEnabled = enabled,
                    )
                }
            },
        )
    }

    // 2. Wireless Cast & Host Display Automation
    DexSettingsGroupCard(
        title = dexCopy("Truyền màn hình & Tự động hóa", "Wireless Cast"),
    ) {
        OpalSwitchRow(
            title = dexCopy("Truyền màn hình không dây (Wi-Fi TLS)", "Wireless Cast (Wi-Fi TLS)"),
            subtitle = if (remoteStatus.wifiEnabled && remoteStatus.lanIp.isNotBlank()) "${remoteStatus.lanIp}:${remoteStatus.wifiPort}" else "",
            checked = remoteStatus.wifiEnabled,
            onCheckedChange = { enabled ->
                bridge.setWifiStreamEnabledAsync(enabled = enabled, port = 19878, bindScope = BridgeProtocol.TlsBindScope.ALL)
            },
        )
        OpalText(
            text = dexCopy("Tốc độ bit mặc định", "Default Cast Bitrate"),
            fontSize = 12.5.sp,
            color = OpalPalette.TextSecondary,
        )
        val bitratePresets = AppPrefs.CAST_BITRATE_PRESETS_KBPS.toList()
        val bitrateIdx = bitratePresets.indexOf(castBitrateKbps).let { if (it >= 0) it else 0 }
        OpalSegmentedRow(
            options = bitratePresets.map { AppPrefs.formatCastBitrateLabel(it) },
            selectedIndex = bitrateIdx,
            onSelect = { idx -> AppPrefs.setCastBitrateKbps(ctx, bitratePresets[idx]) },
        )
        CastAudioQualitySetting()
        DexSettingsDivider()
        OpalSwitchRow(
            title = dexCopy("Tự tắt màn hình điện thoại khi truyền", "Auto screen-off on cast"),
            subtitle = "",
            checked = autoBlackout,
            onCheckedChange = { AppPrefs.setAutoBlackoutOnCast(ctx, it) },
        )
        CastBlackoutModeSetting()
        if (status.connected) {
            DexSettingsActionRow(
                title = dexCopy("Nguồn màn hình điện thoại", "Host Screen Power"),
                subtitle = if (status.hostScreenOff) dexCopy("Đã tắt màn hình (nhấn phím âm lượng để bật)", "Off (volume keys to wake)") else "",
                actionLabel = if (status.hostScreenOff) dexCopy("Bật lại", "Wake") else dexCopy("Tắt màn", "Off"),
                accent = if (status.hostScreenOff) OpalPalette.AccentEmerald else OpalPalette.AccentAmber,
                onClick = { bridge.setHostScreenPowerAsync(screenOn = status.hostScreenOff) },
            )
        }
        OpalSwitchRow(
            title = dexCopy("Tự mở Bàn di chuột khi cắm màn hình rời", "Auto-open Trackpad"),
            subtitle = "",
            checked = autoTrackpad,
            onCheckedChange = { AppPrefs.setAutoShowPhoneTrackpadEnabled(ctx, it) },
        )
        OpalSwitchRow(
            title = stringResource(R.string.settings_auto_dex_title),
            subtitle = stringResource(R.string.settings_auto_dex_sub),
            checked = autoEnterDex,
            onCheckedChange = { AppPrefs.setAutoEnterDexEnabled(ctx, it) },
        )
    }
}
