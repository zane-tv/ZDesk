package io.github.lengsukq.opaldesk.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.BridgeClient
import io.github.lengsukq.opaldesk.ime.ImeEditorSnapshot
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.protocol.BridgeProtocol
import io.github.lengsukq.opaldesk.protocol.DexImeRuntimeState

@Composable
internal fun DexImeSettingsBody(
    connected: Boolean,
    imeState: DexImeRuntimeState,
    bridgeEditor: ImeEditorSnapshot,
    options: List<DexImeOption>,
    displayMode: Int,
    lockedImeId: String,
    muteHostOnCast: Boolean,
    hardKbdMode: Int,
    autoBridgeOnCast: Boolean,
    compact: Boolean,
    showDisplayModeSection: Boolean = true,
    onOpenSystemImeSettings: () -> Unit,
    onApplyConfig: (
        displayMode: Int,
        lockedImeId: String,
        muteHostOnCast: Boolean,
        hardKbdMode: Int,
        autoBridgeOnCast: Boolean,
        toastMsg: String,
    ) -> Unit,
) {
    val cardShape = RoundedCornerShape(13.dp)
    val sectionGap = if (compact) 8.dp else 10.dp

    Column(verticalArrangement = Arrangement.spacedBy(sectionGap)) {
        if (connected && imeState.synced) {
            LiveDaemonImeStatusCard(
                imeState = imeState,
                bridgeEditor = bridgeEditor,
                options = options,
                lockedImeId = lockedImeId,
                compact = compact,
                cardShape = cardShape,
            )
        }

        if (showDisplayModeSection) {
            ImeDisplayLocationCard(
                displayMode = displayMode,
                compact = compact,
                cardShape = cardShape,
                onSelectDisplayMode = { nextMode ->
                    onApplyConfig(
                        nextMode,
                        lockedImeId,
                        muteHostOnCast,
                        hardKbdMode,
                        autoBridgeOnCast,
                        OpalLocalePolicy.pick(
                            vi = "Đã đổi vị trí bộ gõ: ${DexImeCatalog.displayModeTitle(nextMode)}",
                            en = "Keyboard display location: ${DexImeCatalog.displayModeTitle(nextMode)}",
                        ),
                    )
                },
            )
        }

        LockedImeSelectorCard(
            imeState = imeState,
            options = options,
            lockedImeId = lockedImeId,
            compact = compact,
            cardShape = cardShape,
            onOpenSystemImeSettings = onOpenSystemImeSettings,
            onSelectLockedIme = { nextLockedId, toastMsg ->
                onApplyConfig(
                    displayMode,
                    nextLockedId,
                    muteHostOnCast,
                    hardKbdMode,
                    autoBridgeOnCast,
                    toastMsg,
                )
            },
        )
    }
}

@Composable
private fun LiveDaemonImeStatusCard(
    imeState: DexImeRuntimeState,
    bridgeEditor: ImeEditorSnapshot,
    options: List<DexImeOption>,
    lockedImeId: String,
    compact: Boolean,
    cardShape: RoundedCornerShape,
) {
    val activeLabel = DexImeCatalog.resolveLabel(imeState.currentImeId, options)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(OpalPalette.AccentBlue.copy(alpha = if (OpalPalette.isDark) 0.14f else 0.08f))
            .border(0.75.dp, OpalPalette.AccentBlue.copy(alpha = 0.28f), cardShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OpalText(
                text = OpalLocalePolicy.pick(vi = "Bộ gõ hiện tại: $activeLabel", en = "Active IME: $activeLabel"),
                fontSize = if (compact) 11.5.sp else 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = OpalPalette.TextPrimary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            OpalStatusBadge(
                label = DexImeCatalog.effectivePolicyBadge(imeState.effectiveWindowImePolicy),
                color = when (imeState.effectiveWindowImePolicy) {
                    BridgeProtocol.DisplayImePolicy.LOCAL -> OpalPalette.AccentEmerald
                    BridgeProtocol.DisplayImePolicy.HIDE -> OpalPalette.AccentAmber
                    else -> OpalPalette.TextSecondary
                },
            )
        }
        val lockSummary = when {
            imeState.yieldedToDisplay0 ->
                OpalLocalePolicy.pick(
                    vi = "Đang gõ trên màn hình máy, đã tạm trả lại bộ gõ gốc (chạm lại cửa sổ ZDesk để tự tiếp quản)",
                    en = "Typing on phone screen; temporarily yielded to phone IME (tap a ZDesk window to resume)",
                )
            imeState.bridgeImeActive && bridgeEditor.inputActive && bridgeEditor.acceptingText -> {
                val targetPkg = bridgeEditor.packageName.ifEmpty {
                    OpalLocalePolicy.pick(vi = "Cửa sổ", en = "Window")
                }
                OpalLocalePolicy.pick(
                    vi = "Kênh nhập trực tiếp đang hoạt động · Đã gắn ô nhập ($targetPkg)",
                    en = "Direct input bridge active · Attached to editor ($targetPkg)",
                )
            }
            imeState.bridgeImeActive ->
                OpalLocalePolicy.pick(
                    vi = "Kênh nhập trực tiếp đã bật · Không hiện bàn phím ảo cục bộ, không ghi đè khay nhớ tạm",
                    en = "Direct input bridge active · Zero local popup, clipboard untouched (auto-restores on exit)",
                )
            imeState.imeLockApplied &&
                imeState.effectiveWindowImePolicy == BridgeProtocol.DisplayImePolicy.LOCAL ->
                OpalLocalePolicy.pick(
                    vi = "Đã khóa $activeLabel · Hiện ngay trong cửa sổ / màn hình phát (tự khôi phục khi thoát)",
                    en = "Locked to $activeLabel · Opens in desktop / cast window (auto-restores on exit)",
                )
            imeState.imeLockApplied ->
                OpalLocalePolicy.pick(
                    vi = "Đã khóa $activeLabel · Đang hiện trên màn hình máy (tự khôi phục khi thoát)",
                    en = "Locked to $activeLabel · Routed to phone screen (auto-restores on exit)",
                )
            lockedImeId.isNotBlank() && !imeState.dexSessionActive ->
                OpalLocalePolicy.pick(
                    vi = "Đã đặt lịch khóa · Tự chuyển khi vào Bàn làm việc hoặc phát màn hình",
                    en = "Lock scheduled · Switches automatically when entering ZDesk or casting",
                )
            lockedImeId.isNotBlank() && imeState.dexSessionActive ->
                OpalLocalePolicy.pick(
                    vi = "Khóa chưa có hiệu lực (hãy kiểm tra bộ gõ đã bật trong hệ thống chưa)",
                    en = "Lock inactive (verify the selected IME is enabled in system settings)",
                )
            else -> OpalLocalePolicy.pick(
                vi = "Đang dùng bộ gõ mặc định hệ thống (đã bật chống cướp tiêu điểm liên màn hình)",
                en = "Using system default IME (cross-display focus guard active)",
            )
        }
        val kbdNote = if (imeState.physicalKeyboardDetected) {
            OpalLocalePolicy.pick(vi = " · Đã phát hiện bàn phím cứng", en = " · Hardware keyboard detected")
        } else {
            ""
        }
        OpalText(
            text = "$lockSummary$kbdNote",
            fontSize = if (compact) 10.sp else 11.sp,
            color = OpalPalette.TextSecondary,
        )
    }
}

@Composable
private fun ImeDisplayLocationCard(
    displayMode: Int,
    compact: Boolean,
    cardShape: RoundedCornerShape,
    onSelectDisplayMode: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(OpalPalette.ChipFill)
            .border(0.75.dp, OpalPalette.BorderHairline, cardShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OpalText(
            text = OpalLocalePolicy.pick(vi = "Vị trí hiện bộ gõ", en = "Keyboard Display Location"),
            fontSize = if (compact) 11.5.sp else 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = OpalPalette.TextPrimary,
        )
        OpalSegmentedRow(
            options = listOf(
                DexImeCatalog.displayModeTitle(BridgeProtocol.DexImeDisplayMode.AUTO),
                DexImeCatalog.displayModeTitle(BridgeProtocol.DexImeDisplayMode.ALWAYS_LOCAL),
                DexImeCatalog.displayModeTitle(BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST),
            ),
            selectedIndex = displayMode.coerceIn(
                BridgeProtocol.DexImeDisplayMode.AUTO,
                BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST,
            ),
            onSelect = onSelectDisplayMode,
        )
        OpalText(
            text = DexImeCatalog.displayModeDescription(displayMode),
            fontSize = if (compact) 9.8.sp else 10.8.sp,
            color = OpalPalette.TextMuted,
        )
    }
}

@Composable
private fun LockedImeSelectorCard(
    imeState: DexImeRuntimeState,
    options: List<DexImeOption>,
    lockedImeId: String,
    compact: Boolean,
    cardShape: RoundedCornerShape,
    onOpenSystemImeSettings: () -> Unit,
    onSelectLockedIme: (lockedImeId: String, toastMsg: String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(OpalPalette.ChipFill)
            .border(0.75.dp, OpalPalette.BorderHairline, cardShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                OpalText(
                    text = OpalLocalePolicy.pick(vi = "Chế độ bộ gõ (Tự động / Khóa)", en = "IME Mode (Auto / Locked)"),
                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OpalPalette.TextPrimary,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        vi = "Tự động: dùng bộ gõ máy nhận khi phát, dùng bộ gõ cục bộ trên Bàn làm việc & màn hình rời",
                        en = "Auto: receiver IME while casting, local IME on ZDesk & external displays",
                    ),
                    fontSize = if (compact) 9.8.sp else 10.8.sp,
                    color = OpalPalette.TextMuted,
                )
            }
            Spacer(Modifier.width(6.dp))
            OpalButton(
                label = OpalLocalePolicy.pick(vi = "Bàn phím hệ thống", en = "System Keyboards"),
                compact = true,
                filled = false,
                accent = OpalPalette.AccentBlue,
                onClick = onOpenSystemImeSettings,
            )
        }

        ImeRadioOptionRow(
            title = OpalLocalePolicy.pick(vi = "Tự động (Khuyên dùng)", en = "Auto (Recommended)"),
            subtitle = OpalLocalePolicy.pick(
                vi = "Dùng bộ gõ máy nhận khi phát · Dùng bộ gõ cục bộ trên Bàn làm việc & màn hình rời",
                en = "Receiver IME on cast · Local IME on ZDesk & external display",
            ),
            selected = lockedImeId.isBlank(),
            isSystemCurrent = false,
            isBuiltInBridge = false,
            isRecommended = true,
            disabledWarning = false,
            compact = compact,
            onClick = {
                onSelectLockedIme(
                    "",
                    OpalLocalePolicy.pick(vi = "Đã chuyển sang chế độ bộ gõ tự động", en = "Switched to Auto IME mode"),
                )
            },
        )

        if (options.isEmpty()) {
            OpalText(
                text = OpalLocalePolicy.pick(
                    vi = "Chưa thấy bộ gõ hệ thống nào được bật; chạm \"Bàn phím hệ thống\" ở góc trên phải để kiểm tra",
                    en = "No enabled system IMEs found; tap \"System Keyboards\" above to check or refresh",
                ),
                fontSize = 10.5.sp,
                color = OpalPalette.TextMuted,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else {
            options.forEach { opt ->
                Box(modifier = Modifier.fillMaxWidth().height(0.7.dp).background(OpalPalette.DividerColor))
                ImeRadioOptionRow(
                    title = opt.label,
                    subtitle = opt.packageName,
                    selected = lockedImeId == opt.id,
                    isSystemCurrent = imeState.synced && imeState.currentImeId == opt.id,
                    isBuiltInBridge = opt.isBuiltInBridge,
                    isRecommended = DexImeCatalog.isWeTypeIme(opt.id),
                    disabledWarning = !opt.enabledInSystem,
                    compact = compact,
                    onClick = {
                        onSelectLockedIme(
                            opt.id,
                            OpalLocalePolicy.pick(
                                vi = "Đã khóa bộ gõ: ${opt.label} (tự khôi phục khi thoát)",
                                en = "Locked IME: ${opt.label} (auto-restores on exit)",
                            ),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun ImeRadioOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    isSystemCurrent: Boolean,
    isBuiltInBridge: Boolean,
    isRecommended: Boolean = false,
    disabledWarning: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val rowShape = RoundedCornerShape(9.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(
                if (selected) {
                    OpalPalette.AccentBlue.copy(alpha = if (OpalPalette.isDark) 0.18f else 0.10f)
                } else {
                    Color.Transparent
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                OpalText(
                    text = title,
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) OpalPalette.AccentBlue else OpalPalette.TextPrimary,
                    maxLines = 1,
                )
                if (isRecommended) {
                    ImeTagChip(OpalLocalePolicy.pick(vi = "Gợi ý", en = "Rec"), OpalPalette.AccentEmerald)
                }
                if (isBuiltInBridge) {
                    ImeTagChip(OpalLocalePolicy.pick(vi = "Kênh phát", en = "Bridge"), OpalPalette.AccentCyan)
                }
                if (isSystemCurrent) {
                    ImeTagChip(OpalLocalePolicy.pick(vi = "Hiện tại", en = "Active"), OpalPalette.AccentEmerald, bgAlpha = 0.14f)
                }
                if (disabledWarning) {
                    ImeTagChip(OpalLocalePolicy.pick(vi = "Chưa bật", en = "Disabled"), OpalPalette.AccentAmber)
                }
            }
            OpalText(
                text = subtitle,
                fontSize = if (compact) 9.8.sp else 10.8.sp,
                fontFamily = if (isBuiltInBridge) FontFamily.Default else FontFamily.Monospace,
                color = OpalPalette.TextMuted,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (selected) OpalPalette.AccentBlue else Color.Transparent)
                .border(
                    width = if (selected) 0.dp else 1.3.dp,
                    color = if (selected) OpalPalette.AccentBlue else OpalPalette.BorderSubtle,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                OpalText(
                    text = "✓",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun ImeTagChip(label: String, color: Color, bgAlpha: Float = 0.16f) {
    OpalText(
        text = label,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = bgAlpha))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

internal fun applyDexImeConfig(
    ctx: Context,
    connected: Boolean,
    displayMode: Int,
    lockedImeId: String,
    muteHostOnCast: Boolean,
    hardKbdMode: Int,
    autoBridgeOnCast: Boolean,
    successMessage: String,
) {
    BridgeClient.setDexImeConfigAsync(
        ctx = ctx,
        displayMode = displayMode,
        lockedImeId = lockedImeId,
        muteHostOnCast = muteHostOnCast,
        showWithHardKbd = hardKbdMode,
        autoBridgeImeOnCast = autoBridgeOnCast,
    ) { ok, _ ->
        val msg = when {
            !connected -> OpalLocalePolicy.pick(ctx, vi = "Đã lưu cấu hình, sẽ tự áp dụng khi kích hoạt dịch vụ nền", en = "Saved; applies automatically once the daemon is active")
            ok -> successMessage
            else -> OpalLocalePolicy.pick(ctx, vi = "Đã lưu nhưng đồng bộ dịch vụ nền thất bại, vui lòng thử lại", en = "Saved, but failed to sync with daemon; please retry")
        }
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }
}

internal fun openSystemImeSettingsFallback(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: Throwable) {
        Toast.makeText(ctx, OpalLocalePolicy.pick(ctx, vi = "Không thể mở cài đặt bộ gõ hệ thống", en = "Unable to open system keyboard settings"), Toast.LENGTH_SHORT).show()
    }
}
