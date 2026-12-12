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
        title = dexCopy(isZh, "Hồ sơ cấu hình (1–5)", "桌面配置插槽 (1–5)", "Profile Slots (1–5)"),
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
                                    isZh,
                                    "Đã chuyển sang Hồ sơ ${loaded.id + 1} · $slotName",
                                    "已切换到插槽 ${loaded.id + 1} · $slotName",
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
                        isZh,
                        "Hồ sơ hiện tại: ${activeSlot.id + 1} · $activeSlotName",
                        "当前插槽：${activeSlot.id + 1} · $activeSlotName",
                        "Active Slot: ${activeSlot.id + 1} · $activeSlotName",
                    ),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                OpalText(
                    text = if (profileState.hasUnsavedChanges) {
                        dexCopy(
                            isZh,
                            "$slotResBadge · Có thay đổi chưa lưu",
                            "$slotResBadge · 有未保存的实时调整",
                            "$slotResBadge · Unsaved live tweaks",
                        )
                    } else {
                        dexCopy(
                            isZh,
                            "$slotResBadge · Đã lưu ${activeSlot.savedLayout.size} cửa sổ",
                            "$slotResBadge · 已保存 ${activeSlot.savedLayout.size} 个窗口布局",
                            "$slotResBadge · ${activeSlot.savedLayout.size} saved windows",
                        )
                    },
                    fontSize = 11.5.sp,
                    color = if (profileState.hasUnsavedChanges) OpalPalette.AccentAmber else OpalPalette.TextSecondary,
                )
            }
            OpalButton(
                label = dexCopy(isZh, "Lưu hồ sơ", "保存到当前插槽", "Save Slot"),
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
                            isZh,
                            "Đã lưu vào Hồ sơ ${profileState.activeSlotId + 1}",
                            "已保存到插槽 ${profileState.activeSlotId + 1}",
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
                    isZh,
                    "Điều phối tác vụ · Đã lưu ${savedStage.groups.size} nhóm / ${savedStage.windowCount} ứng dụng",
                    "工作台 · 已保存 ${savedStage.groups.size} 个任务组 / ${savedStage.windowCount} 个应用",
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
                label = dexCopy(isZh, "Khôi phục không gian Điều phối", "恢复已保存的工作台", "Restore saved Stage"),
                compact = true, enabled = !uiState.stage.busy, filled = false,
                onClick = { ProfileConfigStore.requestStageRestore(activeSlot.id) },
            )
        }
        OpalSwitchRow(
            title = dexCopy(isZh, "Tự chọn hồ sơ theo màn hình", "按显示设备自动匹配插槽", "Auto-match slot by display"),
            subtitle = "",
            checked = profileState.autoMatchTargetSlot,
            onCheckedChange = { ProfileConfigStore.setAutoMatchTargetSlot(ctx, it) },
        )
    }

    // 3. Desktop Widgets & Quick Actions
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Tiện ích Bàn làm việc", "桌面小组件", "Desktop Widgets"),
    ) {
        DexSettingsActionRow(
            title = dexCopy(isZh, "Kho tiện ích", "组件商店", "Widget Store"),
            subtitle = "",
            actionLabel = dexCopy(isZh, "Mở", "打开", "Open"),
            filled = true,
            onClick = {
                onDismiss()
                onOpenWidgetStore()
            },
        )
        DexSettingsDivider()
        DexSettingsActionRow(
            title = dexCopy(isZh, "Sửa Bàn làm việc", "编辑桌面", "Edit Desktop"),
            subtitle = "",
            actionLabel = if (uiState.isWidgetEditMode) {
                dexCopy(isZh, "Xong", "退出编辑", "Done")
            } else {
                dexCopy(isZh, "Chỉnh sửa", "开始编辑", "Edit")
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
        title = dexCopy(isZh, "Vị trí Thanh ứng dụng", "Dock 位置", "Dock Position"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OpalText(
                text = dexCopy(isZh, "Cạnh neo", "停靠边缘", "Dock Edge"),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (canChangePosition) OpalPalette.TextSecondary else OpalPalette.TextMuted,
            )
            if (!canChangePosition) {
                OpalStatusBadge(
                    label = if (!dockVisible) {
                        dexCopy(isZh, "Bật Thanh ứng dụng ở mục Bố cục", "请在布局与工具栏中开启 Dock", "Enable Dock in Layout & toolbars")
                    } else {
                        dexCopy(isZh, "Đang dùng chế độ Nút nổi", "小白点模式已启用", "Orb mode active")
                    },
                    color = OpalPalette.AccentAmber,
                )
            } else if (topBarVisible) {
                OpalStatusBadge(
                    label = dexCopy(isZh, "Tắt Thanh trên để neo cạnh trên", "顶栏开启时不可置顶", "Top disabled with Top Bar"),
                    color = OpalPalette.AccentAmber,
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().alpha(if (canChangePosition) 1f else 0.42f)) {
            OpalSegmentedRow(
                options = when {
                    OpalLocalePolicy.isVietnamese(ctx) -> listOf("Dưới", "Trên", "Trái", "Phải")
                    isZh -> listOf("底部", "顶部", "左侧", "右侧")
                    else -> listOf("Bottom", "Top", "Left", "Right")
                },
                selectedIndex = DockPosition.entries.indexOf(effectivePos).coerceAtLeast(0),
                disabledIndices = disabledPositionIndices,
                onDisabledSelect = {
                    Toast.makeText(
                        ctx,
                        dexCopy(
                            isZh,
                            "Thanh trạng thái trên đang bật — hãy tắt để đặt Thanh ứng dụng ở cạnh trên",
                            "已开启顶部菜单栏，Dock 不可置顶（关闭顶栏后可选择）",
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
                                isZh,
                                "Thanh trạng thái trên đang bật — hãy tắt để đặt Thanh ứng dụng ở cạnh trên",
                                "已开启顶部菜单栏，Dock 不可置顶（关闭顶栏后可选择）",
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
        title = dexCopy(isZh, "Kích cỡ & Kiểu dáng", "尺寸与外观", "Size & Style"),
    ) {
        OpalText(
            text = dexCopy(isZh, "Kích cỡ Thanh ứng dụng", "底栏尺寸", "Dock Size"),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = OpalPalette.TextSecondary,
        )
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Gọn", "Tiêu chuẩn", "Lớn")
                isZh -> listOf("紧凑", "标准", "大号")
                else -> listOf("Compact", "Standard", "Large")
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
            text = dexCopy(isZh, "Chất liệu kính mờ", "玻璃质感", "Glass Finish"),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = OpalPalette.TextSecondary,
        )
        DockFinishPreview(config, isZh) { style ->
            DockCustomizationStore.update(ctx) { it.copy(glassStyle = style) }
            AppPrefs.setDockOpacity(ctx, config.copy(glassStyle = style).toDockOpacity())
        }
        OpalSwitchRow(
            title = dexCopy(isZh, "Kiểu thanh nổi bo tròn", "悬浮胶囊样式", "Floating Pill Style"),
            subtitle = "",
            checked = config.floatingStyle,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(floatingStyle = enabled) }
            },
        )
    }

    DexSettingsGroupCard(
        title = dexCopy(isZh, "Hành vi Thanh ứng dụng", "Dock 行为", "Dock Behavior"),
    ) {
        OpalSwitchRow(
            title = dexCopy(isZh, "Tự ẩn Thanh ứng dụng", "自动隐藏底栏", "Auto-hide Dock"),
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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OpalText(
                    text = dexCopy(isZh, "Độ trễ tự ẩn (2–10 giây)", "自动隐藏时长（2–10 秒）", "Auto-hide Delay (2–10s)"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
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
            text = dexCopy(isZh, "Thành phần hiển thị", "底栏元素", "Dock Elements"),
            fontSize = 12.5.sp, color = OpalPalette.TextSecondary,
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Hiện ứng dụng đang mở", "显示运行中应用", "Show Running Apps"),
            subtitle = "",
            checked = config.showRunningApps,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(showRunningApps = enabled) }
            },
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Hiện chấm báo đang chạy", "显示运行指示点", "Show Running Dots"),
            subtitle = "",
            checked = config.showRunningDots,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(showRunningDots = enabled) }
            },
        )
    }
    // 2. Orb Mode (小白点模式 / 悬浮球) dedicated frosted glass card
    DexSettingsGroupCard(
        title = dexCopy(isZh, "Chế độ Nút nổi", "小白点模式", "Floating Orb"),
    ) {
        OpalSwitchRow(
            title = dexCopy(isZh, "Bật chế độ Nút nổi", "启用小白点模式", "Enable Floating Orb"),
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
                text = dexCopy(isZh, "Độ đậm Nút nổi", "小白点透明度", "Orb Opacity"),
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
            title = dexCopy(isZh, "Tự bám cạnh màn hình", "靠边自动吸附", "Auto-snap to edge"),
            subtitle = "",
            checked = config.orbSnapToEdge,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(orbSnapToEdge = enabled) }
            },
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Tự mở khi rê con trỏ", "鼠标悬浮自动展开", "Expand on pointer hover"),
            subtitle = "",
            checked = config.orbHoverExpand,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(orbHoverExpand = enabled) }
            },
        )
        OpalSwitchRow(
            title = dexCopy(isZh, "Làm mờ khi chờ", "闲置半透明", "Dim when idle"),
            subtitle = "",
            checked = config.orbIdleDim,
            onCheckedChange = { enabled ->
                DockCustomizationStore.update(ctx) { it.copy(orbIdleDim = enabled) }
            },
        )
    }

    DexSettingsGroupCard(
        title = dexCopy(isZh, "Khôi phục Thanh ứng dụng", "恢复 Dock 设置", "Restore Dock Settings"),
    ) {
        var confirmReset by remember { mutableStateOf(false) }
        if (!confirmReset) {
            DexSettingsActionRow(
                title = dexCopy(isZh, "Đặt lại Thanh ứng dụng mặc định", "恢复默认 Dock", "Reset Default Dock"),
                subtitle = dexCopy(isZh, "Sẽ thay thế bố cục và kiểu dáng Thanh ứng dụng hiện tại.", "将替换当前 Dock 的布局和外观。", "Replaces your current Dock layout and appearance."),
                actionLabel = dexCopy(isZh, "Đặt lại…", "恢复默认…", "Reset…"),
                accent = OpalPalette.AccentAmber,
                onClick = { confirmReset = true },
            )
        } else {
            OpalText(
                text = dexCopy(isZh, "Xác nhận khôi phục Thanh ứng dụng về mặc định?", "确定用默认设置替换当前 Dock 配置？", "Replace the current Dock configuration with its defaults?"),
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
                    label = dexCopy(isZh, "Đặt lại", "恢复默认", "Reset Dock"),
                    accent = OpalPalette.AccentAmber, compact = true, modifier = Modifier.weight(1f),
                    onClick = {
                        confirmReset = false
                        DockCustomizationStore.reset(ctx)
                        AppPrefs.resetDockAppearance(ctx)
                        io.github.lengsukq.opaldesk.bar.BarLayoutStore.reset(ctx, io.github.lengsukq.opaldesk.bar.BarKind.DOCK)
                        Toast.makeText(ctx, dexCopy(isZh, "Đã khôi phục Thanh ứng dụng mặc định", "已恢复默认 Dock 配置", "Dock settings reset to defaults"), Toast.LENGTH_SHORT).show()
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
        title = dexCopy(isZh, "Độ phân giải, DPI & Tần số quét", "分辨率、DPI 与帧率", "Display & DPI"),
    ) {
        OpalText(text = dexCopy(isZh, "Tần số khung hình mục tiêu (FPS)", "目标帧率 (FPS)", "Target FPS"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val fpsValues = listOf(0, 60, 90, 120)
        val fpsIdx = fpsValues.indexOf(curFps).let { if (it >= 0) it else 0 }
        OpalSegmentedRow(
            options = listOf(dexCopy(isZh, "Tự động", "自动", "Auto"), "60Hz", "90Hz", "120Hz"),
            selectedIndex = fpsIdx,
            onSelect = { idx -> bridge.updateDisplayPrefsAsync(fpsValues[idx], curDpiPct, status.windowSupersampleMode) },
        )

        OpalText(text = dexCopy(isZh, "Tỉ lệ DPI nội dung cửa sổ", "窗口内容 DPI 缩放", "Window DPI Scale"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        io.github.lengsukq.opaldesk.ui.OpalNumericControl(
            value = curDpiPct.toFloat(),
            range = io.github.lengsukq.opaldesk.input.DisplayTuningBounds.MIN_DPI_SCALE_PERCENT.toFloat()..
                io.github.lengsukq.opaldesk.input.DisplayTuningBounds.MAX_DPI_SCALE_PERCENT.toFloat(),
            defaultValue = 100f, suffix = "%", step = 1f,
            onCommit = { bridge.updateDisplayPrefsAsync(curFps, it.roundToInt(), status.windowSupersampleMode) },
        )

        OpalText(text = dexCopy(isZh, "DPI tùy chỉnh toàn cục", "全局自定义 DPI", "Global Custom DPI"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Tự động", "Tùy chỉnh")
                isZh -> listOf("自动", "自定义")
                else -> listOf("Auto", "Custom")
            },
            selectedIndex = if (curGlobalDpi > 0) 1 else 0,
            onSelect = { idx -> bridge.setGlobalCustomDpiAsync(ctx, if (idx == 0) 0 else curGlobalDpi.takeIf { it > 0 } ?: 240) },
        )
        if (curGlobalDpi > 0) io.github.lengsukq.opaldesk.ui.OpalNumericControl(
            value = curGlobalDpi.toFloat(), range = ProfileConfigStore.MIN_DPI.toFloat()..ProfileConfigStore.MAX_DPI.toFloat(),
            defaultValue = 240f, suffix = " DPI", step = 1f,
            onCommit = { bridge.setGlobalCustomDpiAsync(ctx, it.roundToInt()) },
        )

        OpalText(text = dexCopy(isZh, "Độ sắc nét kết xuất cửa sổ", "窗口渲染清晰度", "Window Clarity"), fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val ssIdx = status.windowSupersampleMode.coerceIn(BridgeProtocol.WindowSupersample.COMPAT, BridgeProtocol.WindowSupersample.NATIVE_1X)
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Tương thích", "Cân bằng", "Gốc 1:1")
                isZh -> listOf("兼容优先", "均衡清晰", "原生 1:1")
                else -> listOf("Compat", "Balanced", "Native 1x")
            },
            selectedIndex = ssIdx,
            onSelect = { idx -> bridge.updateDisplayPrefsAsync(curFps, curDpiPct, idx) },
        )

        DexSettingsDivider()
        OpalSegmentedRow(
            options = when {
                OpalLocalePolicy.isVietnamese(ctx) -> listOf("Tự động màn hình rời", "Trình chiếu độc lập")
                isZh -> listOf("外接屏自动模式", "独立演示模式")
                else -> listOf("Auto External", "Presentation")
            },
            selectedIndex = projectionMode.coerceIn(AppPrefs.PROJECTION_MODE_AUTO, AppPrefs.PROJECTION_MODE_PRESENTATION),
            onSelect = { AppPrefs.setExternalProjectionMode(ctx, it) },
        )
        io.github.lengsukq.opaldesk.ui.WiredStabilityCompatibilitySetting()
        io.github.lengsukq.opaldesk.ui.WiredDisplayRotationOptions()
        OpalSwitchRow(
            title = dexCopy(isZh, "Xuất nguyên bản 1:1 màn hình rời", "外接屏原生 1:1 输出", "External Native 1:1"),
            subtitle = dexCopy(isZh, "Lưu theo Hồ sơ ${activeSlot.id + 1} ($activeSlotName)", "随槽位 ${activeSlot.id + 1} ($activeSlotName) 保存", "Bound to Slot ${activeSlot.id + 1} ($activeSlotName)"),
            checked = native1To1,
            onCheckedChange = { enabled ->
                if (isLocalSlot) {
                    Toast.makeText(
                        ctx,
                        dexCopy(isZh, "Hồ sơ 1 luôn dùng màn hình máy, hãy chọn Hồ sơ 2–5", "槽位 1 固定跟随本机主屏，请先切换至槽位 2–5", "Slot 1 keeps device native; select Slots 2–5"),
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
            title = dexCopy(isZh, "Tự áp dụng độ phân giải tùy chỉnh", "自动应用自定义分辨率", "Auto-apply Custom Resolution"),
            subtitle = if (isLocalSlot) {
                dexCopy(isZh, "Hồ sơ màn hình máy không ghi đè màn hình chính", "本机桌面槽位不可覆写主屏", "Local slot keeps device native")
            } else {
                val resText = slotCustomRes.localizedDisplayText(OpalLocalePolicy.currentEffectiveTag(ctx))
                dexCopy(isZh, "Hồ sơ ${activeSlot.id + 1} · $resText", "槽位 ${activeSlot.id + 1} · $resText", "Slot ${activeSlot.id + 1} · $resText")
            },
            checked = autoCustomRes,
            onCheckedChange = { enabled ->
                if (isLocalSlot) {
                    Toast.makeText(
                        ctx,
                        dexCopy(isZh, "Hồ sơ 1 luôn dùng màn hình máy, hãy chọn Hồ sơ 2–5", "槽位 1 固定跟随本机主屏，请先切换至槽位 2–5", "Slot 1 keeps device native; select Slots 2–5"),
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
        title = dexCopy(isZh, "Truyền màn hình & Tự động hóa", "无线投屏与联动", "Wireless Cast"),
    ) {
        OpalSwitchRow(
            title = dexCopy(isZh, "Truyền màn hình không dây (Wi-Fi TLS)", "无线投屏服务 (Wi-Fi TLS)", "Wireless Cast (Wi-Fi TLS)"),
            subtitle = if (remoteStatus.wifiEnabled && remoteStatus.lanIp.isNotBlank()) "${remoteStatus.lanIp}:${remoteStatus.wifiPort}" else "",
            checked = remoteStatus.wifiEnabled,
            onCheckedChange = { enabled ->
                bridge.setWifiStreamEnabledAsync(enabled = enabled, port = 19878, bindScope = BridgeProtocol.TlsBindScope.ALL)
            },
        )
        OpalText(
            text = dexCopy(isZh, "Tốc độ bit mặc định", "默认投屏码率", "Default Cast Bitrate"),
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
            title = dexCopy(isZh, "Tự tắt màn hình điện thoại khi truyền", "外接/投屏时自动息屏", "Auto screen-off on cast"),
            subtitle = "",
            checked = autoBlackout,
            onCheckedChange = { AppPrefs.setAutoBlackoutOnCast(ctx, it) },
        )
        CastBlackoutModeSetting()
        if (status.connected) {
            DexSettingsActionRow(
                title = dexCopy(isZh, "Nguồn màn hình điện thoại", "手机主屏电源", "Host Screen Power"),
                subtitle = if (status.hostScreenOff) dexCopy(isZh, "Đã tắt màn hình (nhấn phím âm lượng để bật)", "已息屏（可用音量键唤醒）", "Off (volume keys to wake)") else "",
                actionLabel = if (status.hostScreenOff) dexCopy(isZh, "Bật lại", "点亮", "Wake") else dexCopy(isZh, "Tắt màn", "息屏", "Off"),
                accent = if (status.hostScreenOff) OpalPalette.AccentEmerald else OpalPalette.AccentAmber,
                onClick = { bridge.setHostScreenPowerAsync(screenOn = status.hostScreenOff) },
            )
        }
        OpalSwitchRow(
            title = dexCopy(isZh, "Tự mở Bàn di chuột khi cắm màn hình rời", "外接时自动打开触控板", "Auto-open Trackpad"),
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
