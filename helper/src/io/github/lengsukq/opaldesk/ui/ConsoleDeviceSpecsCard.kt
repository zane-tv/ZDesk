package io.github.lengsukq.opaldesk.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Display
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.R
import io.github.lengsukq.opaldesk.protocol.RemoteStreamStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Immutable local hardware & system telemetry snapshot displayed in [ConsoleDeviceSpecsCard].
 */
data class LocalDeviceSpecsSnapshot(
    val manufacturer: String = "",
    val model: String = "",
    val brand: String = "",
    val soc: String = "",
    val abi: String = "",
    val cpuCores: Int = 0,
    val androidRelease: String = "",
    val androidSdk: Int = 0,
    val screenWidth: Int = 0,
    val screenHeight: Int = 0,
    val screenRefreshHz: Int = 0,
    val ramTotalMb: Long = 0L,
    val ramAvailMb: Long = 0L,
    val storageTotalMb: Long = 0L,
    val storageAvailMb: Long = 0L,
    val batteryPct: Int = -1,
    val batteryTempC: Double? = null,
    val batteryCharging: Boolean = false,
    val localIp: String = "",
) {
    val ramUsedMb: Long
        get() = (ramTotalMb - ramAvailMb).coerceIn(0L, ramTotalMb.coerceAtLeast(0L))

    val storageUsedMb: Long
        get() = (storageTotalMb - storageAvailMb).coerceIn(0L, storageTotalMb.coerceAtLeast(0L))
}

/**
 * Pure JVM-testable formatting and parsing helpers for [LocalDeviceSpecsSnapshot].
 */
object DeviceSpecsFormatter {
    fun formatModelHeadline(manufacturer: String, model: String): String {
        val mfg = manufacturer.trim()
        val mdl = model.trim()
        if (mfg.isEmpty()) return mdl
        if (mdl.isEmpty()) return mfg
        return if (mdl.startsWith(mfg, ignoreCase = true)) mdl else "$mfg $mdl"
    }

    fun formatGb(mb: Long): String {
        if (mb <= 0L) return "—"
        val gb = mb / 1024.0
        return if (gb >= 100.0) {
            String.format(Locale.US, "%.0f GB", gb)
        } else {
            String.format(Locale.US, "%.1f GB", gb)
        }
    }

    fun formatUsedOfTotalGb(usedMb: Long, totalMb: Long): String {
        if (totalMb <= 0L) return "—"
        val clampedUsed = usedMb.coerceIn(0L, totalMb)
        val usedGb = clampedUsed / 1024.0
        val totalGb = totalMb / 1024.0
        val usedStr = if (usedGb >= 100.0) {
            String.format(Locale.US, "%.0f", usedGb)
        } else {
            String.format(Locale.US, "%.1f", usedGb)
        }
        val totalStr = if (totalGb >= 100.0) {
            String.format(Locale.US, "%.0f", totalGb)
        } else {
            String.format(Locale.US, "%.1f", totalGb)
        }
        return "$usedStr / $totalStr GB"
    }

    fun usageFraction(usedMb: Long, totalMb: Long): Float {
        if (totalMb <= 0L) return 0f
        return (usedMb.coerceIn(0L, totalMb).toDouble() / totalMb.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    fun usagePercent(usedMb: Long, totalMb: Long): Int {
        if (totalMb <= 0L) return 0
        return (usageFraction(usedMb, totalMb) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun formatBatteryTempC(tempC: Double?): String {
        if (tempC == null || !tempC.isFinite() || tempC <= -40.0 || tempC >= 120.0) return ""
        return String.format(Locale.US, "%.1f°C", tempC)
    }

    fun formatBatteryHeadline(batteryPct: Int, tempC: Double?): String {
        val pctPart = if (batteryPct in 0..100) "$batteryPct%" else ""
        val tempPart = formatBatteryTempC(tempC)
        return when {
            pctPart.isNotEmpty() && tempPart.isNotEmpty() -> "$pctPart · $tempPart"
            pctPart.isNotEmpty() -> pctPart
            tempPart.isNotEmpty() -> tempPart
            else -> "—"
        }
    }

    fun formatResolution(width: Int, height: Int): String =
        if (width > 0 && height > 0) "${width}×${height}" else "—"

    fun formatRefreshHz(hz: Int): String =
        if (hz > 0) "$hz Hz" else "—"

    fun resolveSocModel(vararg candidates: String?): String {
        for (raw in candidates) {
            val s = raw?.trim().orEmpty()
            if (s.isNotEmpty() && !s.equals("unknown", ignoreCase = true) && !s.equals("default", ignoreCase = true)) {
                return s
            }
        }
        return ""
    }

    fun parseProcMemInfoMb(meminfoText: String?): Pair<Long, Long> {
        if (meminfoText.isNullOrBlank()) return 0L to 0L
        var totalKb = -1L
        var availKb = -1L
        var freeKb = 0L
        var buffersKb = 0L
        var cachedKb = 0L
        for (raw in meminfoText.lineSequence()) {
            val line = raw.trim()
            when {
                line.startsWith("MemTotal:") -> totalKb = extractFirstLong(line.substringAfter(':'))
                line.startsWith("MemAvailable:") -> availKb = extractFirstLong(line.substringAfter(':'))
                line.startsWith("MemFree:") -> extractFirstLong(line.substringAfter(':')).takeIf { it >= 0L }?.let { freeKb = it }
                line.startsWith("Buffers:") -> extractFirstLong(line.substringAfter(':')).takeIf { it >= 0L }?.let { buffersKb = it }
                line.startsWith("Cached:") -> extractFirstLong(line.substringAfter(':')).takeIf { it >= 0L }?.let { cachedKb = it }
            }
        }
        if (totalKb <= 0L) return 0L to 0L
        val effectiveAvailKb = if (availKb >= 0L) availKb else (freeKb + buffersKb + cachedKb)
        val totalMb = totalKb / 1024L
        val availMb = (effectiveAvailKb / 1024L).coerceIn(0L, totalMb)
        return totalMb to availMb
    }

    const val MASKED_IPV4 = "•••.•••.•••.•••"
    const val MASKED_IPV6 = "••••:••••:••••"

    /**
     * Masks an IPv4 or IPv6 address (optionally with `:port`) for privacy-by-default UI display.
     * Blank input stays blank so callers can display an offline state.
     */
    fun maskIpAddress(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.count { it == ':' } >= 2) MASKED_IPV6 else MASKED_IPV4
    }

    /**
     * Formats an IP address for display, keeping it masked until the user explicitly reveals it.
     */
    fun formatDisplayIp(raw: String?, revealed: Boolean): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        return if (revealed) trimmed else maskIpAddress(trimmed)
    }

    private fun extractFirstLong(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return -1L
        val digits = trimmed.takeWhile { it.isDigit() }
        return digits.toLongOrNull() ?: -1L
    }
}

private const val SPECS_REFRESH_INTERVAL_MS = 5_000L

/**
 * Collapsible Liquid Glass card on the Phone Console Home tab surfacing live local hardware
 * identity, processor/OS/display/battery/network specs, and animated RAM & Storage usage bars.
 */
@Composable
fun ConsoleDeviceSpecsCard(
    remote: RemoteStreamStatus,
    navController: ConsoleNavigationController? = null,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val staticSpecs = remember(ctx) { readLocalStaticSpecs(ctx) }
    var specs by remember(staticSpecs) { mutableStateOf(staticSpecs) }
    var ipRevealed by remember { mutableStateOf(false) }

    LaunchedEffect(ctx, staticSpecs, remote.lanIp) {
        while (true) {
            val updated = withContext(Dispatchers.IO) {
                enrichLocalDynamicSpecs(ctx, staticSpecs, remote.lanIp)
            }
            specs = updated
            delay(SPECS_REFRESH_INTERVAL_MS)
        }
    }

    val unknownLabel = stringResource(R.string.device_specs_unknown)
    val modelHeadline = DeviceSpecsFormatter.formatModelHeadline(specs.manufacturer, specs.model)
        .ifBlank { unknownLabel }
    val subtitle = stringResource(
        R.string.device_specs_subtitle_fmt,
        specs.model.ifBlank { modelHeadline },
        specs.androidRelease.ifBlank { "?" },
        specs.androidSdk,
    )
    val batterySummary = DeviceSpecsFormatter.formatBatteryHeadline(specs.batteryPct, specs.batteryTempC)
    val summaryBadge = when {
        batterySummary != "—" -> batterySummary
        specs.ramTotalMb > 0L -> "${stringResource(R.string.device_specs_ram_label)} ${DeviceSpecsFormatter.usagePercent(specs.ramUsedMb, specs.ramTotalMb)}%"
        else -> ""
    }
    val tempC = specs.batteryTempC
    val summaryAccent = when {
        tempC != null && tempC >= 43.0 -> OpalPalette.AccentAmber
        specs.batteryCharging -> OpalPalette.AccentEmerald
        else -> OpalPalette.AccentBlue
    }

    OpalCollapsibleSectionCard(
        title = stringResource(R.string.device_specs_title),
        sectionKey = ConsoleSectionKeys.DEVICE_SPECS,
        controller = navController,
        subtitle = subtitle,
        summaryText = summaryBadge,
        summaryAccent = summaryAccent,
        defaultExpanded = true,
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Row 1: Model & Processor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeviceSpecTile(
                    label = stringResource(R.string.device_specs_model_label),
                    primary = modelHeadline,
                    secondary = specs.brand.takeIf { it.isNotBlank() && !it.equals(specs.manufacturer, ignoreCase = true) }
                        ?: specs.manufacturer.ifBlank { unknownLabel },
                    modifier = Modifier.weight(1f),
                )
                DeviceSpecTile(
                    label = stringResource(R.string.device_specs_processor_label),
                    primary = specs.soc.ifBlank { unknownLabel },
                    secondary = stringResource(
                        R.string.device_specs_cores_abi_fmt,
                        specs.cpuCores.coerceAtLeast(1),
                        specs.abi.ifBlank { "arm64" },
                    ),
                    modifier = Modifier.weight(1f),
                )
            }

            // Row 2: System & Display
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeviceSpecTile(
                    label = stringResource(R.string.device_specs_system_label),
                    primary = "Android ${specs.androidRelease.ifBlank { "?" }}",
                    secondary = stringResource(R.string.device_specs_api_fmt, specs.androidSdk),
                    modifier = Modifier.weight(1f),
                )
                DeviceSpecTile(
                    label = stringResource(R.string.device_specs_display_label),
                    primary = DeviceSpecsFormatter.formatResolution(specs.screenWidth, specs.screenHeight),
                    secondary = DeviceSpecsFormatter.formatRefreshHz(specs.screenRefreshHz),
                    modifier = Modifier.weight(1f),
                )
            }

            // Row 3: Battery & Network
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeviceSpecTile(
                    label = stringResource(R.string.device_specs_battery_label),
                    primary = batterySummary,
                    secondary = stringResource(
                        if (specs.batteryCharging) R.string.device_specs_charging else R.string.device_specs_on_battery,
                    ),
                    accent = if (specs.batteryCharging) OpalPalette.AccentEmerald else null,
                    modifier = Modifier.weight(1f),
                )
                val ipText = specs.localIp.ifBlank { remote.lanIp }
                val hasIp = ipText.isNotBlank()
                val networkPrimary = if (hasIp) {
                    DeviceSpecsFormatter.formatDisplayIp(ipText, revealed = ipRevealed)
                } else {
                    stringResource(R.string.device_specs_offline)
                }
                val networkSecondary = when {
                    !hasIp -> stringResource(R.string.device_specs_network_lan)
                    !ipRevealed -> stringResource(R.string.device_specs_ip_hidden_hint)
                    remote.isLanShareActive -> stringResource(R.string.device_specs_network_cast_ready)
                    else -> stringResource(R.string.device_specs_ip_revealed_hint)
                }
                val networkToggleLabel = stringResource(
                    if (ipRevealed) R.string.device_specs_ip_hide_action else R.string.device_specs_ip_show_action,
                )
                DeviceSpecTile(
                    label = stringResource(R.string.device_specs_network_label),
                    primary = networkPrimary,
                    secondary = networkSecondary,
                    accent = if (hasIp && ipRevealed && remote.isLanShareActive) OpalPalette.AccentCyan else null,
                    primaryMonospace = hasIp,
                    privacyRevealed = if (hasIp) ipRevealed else null,
                    onClickLabel = if (hasIp) networkToggleLabel else null,
                    onClick = if (hasIp) ({ ipRevealed = !ipRevealed }) else null,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(2.dp))

            // Visual usage bars: RAM & Storage
            DeviceSpecUsageBar(
                label = stringResource(R.string.device_specs_ram_label),
                usedMb = specs.ramUsedMb,
                totalMb = specs.ramTotalMb,
                normalStartColor = OpalPalette.AccentBlue,
                normalEndColor = OpalPalette.AccentCyan,
            )
            DeviceSpecUsageBar(
                label = stringResource(R.string.device_specs_storage_label),
                usedMb = specs.storageUsedMb,
                totalMb = specs.storageTotalMb,
                normalStartColor = OpalPalette.AccentEmerald,
                normalEndColor = OpalPalette.AccentCyan,
            )
        }
    }
}

@Composable
private fun DeviceSpecTile(
    label: String,
    primary: String,
    secondary: String,
    accent: Color? = null,
    primaryMonospace: Boolean = false,
    privacyRevealed: Boolean? = null,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            role = Role.Button,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(OpalPalette.ChipFill)
            .border(0.75.dp, OpalPalette.BorderHairline, shape)
            .then(clickModifier)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OpalText(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = OpalPalette.TextMuted,
                maxLines = 1,
            )
            if (privacyRevealed != null) {
                PrivacyEyeGlyph(
                    revealed = privacyRevealed,
                    tint = if (privacyRevealed) OpalPalette.AccentCyan else OpalPalette.TextMuted,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        OpalText(
            text = primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (primaryMonospace) FontFamily.Monospace else null,
            color = accent ?: OpalPalette.TextPrimary,
            maxLines = 1,
        )
        OpalText(
            text = secondary,
            fontSize = 11.sp,
            color = OpalPalette.TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun PrivacyEyeGlyph(
    revealed: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 1.35.dp.toPx()
        val eyePath = Path().apply {
            moveTo(w * 0.08f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.12f, w * 0.92f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.88f, w * 0.08f, h * 0.50f)
            close()
        }
        drawPath(
            path = eyePath,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        drawCircle(
            color = tint,
            radius = w * 0.13f,
            center = Offset(w * 0.50f, h * 0.50f),
        )
        if (!revealed) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.84f),
                end = Offset(w * 0.84f, h * 0.16f),
                strokeWidth = sw,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun DeviceSpecUsageBar(
    label: String,
    usedMb: Long,
    totalMb: Long,
    normalStartColor: Color,
    normalEndColor: Color,
) {
    val targetFraction = DeviceSpecsFormatter.usageFraction(usedMb, totalMb)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "deviceSpecUsageBar",
    )
    val pct = DeviceSpecsFormatter.usagePercent(usedMb, totalMb)
    val usageDetail = if (totalMb > 0L) {
        "${DeviceSpecsFormatter.formatUsedOfTotalGb(usedMb, totalMb)} · $pct%"
    } else {
        "—"
    }
    val barBrush = when {
        pct >= 92 -> Brush.horizontalGradient(listOf(OpalPalette.AccentDanger, OpalPalette.AccentAmber))
        pct >= 80 -> Brush.horizontalGradient(listOf(OpalPalette.AccentAmber, OpalPalette.AccentBlue))
        else -> Brush.horizontalGradient(listOf(normalStartColor, normalEndColor))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OpalPalette.ChipFill)
            .border(0.75.dp, OpalPalette.BorderHairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OpalText(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = OpalPalette.TextPrimary,
                maxLines = 1,
            )
            OpalText(
                text = usageDetail,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                color = OpalPalette.TextSecondary,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(OpalPalette.DividerColor),
        ) {
            if (animatedFraction > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barBrush),
                )
            }
        }
    }
}

private fun readLocalStaticSpecs(ctx: Context): LocalDeviceSpecsSnapshot {
    val socFromBuild = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { Build.SOC_MODEL.orEmpty() }.getOrDefault("")
    } else {
        ""
    }
    val soc = DeviceSpecsFormatter.resolveSocModel(
        socFromBuild,
        readSystemProp("ro.soc.model"),
        readSystemProp("ro.hardware.chipname"),
        readSystemProp("ro.board.platform"),
        readSystemProp("ro.mediatek.platform"),
        Build.HARDWARE,
    )
    val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
    val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    val (screenW, screenH, refreshHz) = readLocalDisplaySpecs(ctx)
    return LocalDeviceSpecsSnapshot(
        manufacturer = Build.MANUFACTURER.orEmpty().trim(),
        model = Build.MODEL.orEmpty().trim(),
        brand = Build.BRAND.orEmpty().trim(),
        soc = soc,
        abi = abi,
        cpuCores = cores,
        androidRelease = Build.VERSION.RELEASE.orEmpty().trim(),
        androidSdk = Build.VERSION.SDK_INT,
        screenWidth = screenW,
        screenHeight = screenH,
        screenRefreshHz = refreshHz,
    )
}

private fun enrichLocalDynamicSpecs(
    ctx: Context,
    base: LocalDeviceSpecsSnapshot,
    fallbackLanIp: String,
): LocalDeviceSpecsSnapshot {
    val (ramTotalMb, ramAvailMb) = readLocalRamMb(ctx)
    val (storageTotalMb, storageAvailMb) = readLocalStorageMb()
    val (batteryPct, tempC, charging) = readLocalBattery(ctx)
    val localIp = fallbackLanIp.trim().ifEmpty { resolveLocalIpv4Address() }
    return base.copy(
        ramTotalMb = ramTotalMb,
        ramAvailMb = ramAvailMb,
        storageTotalMb = storageTotalMb,
        storageAvailMb = storageAvailMb,
        batteryPct = batteryPct,
        batteryTempC = tempC,
        batteryCharging = charging,
        localIp = localIp,
    )
}

private fun readLocalDisplaySpecs(ctx: Context): Triple<Int, Int, Int> {
    val display = runCatching { ctx.display }.getOrNull()
        ?: runCatching {
            (ctx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)
                ?.getDisplay(Display.DEFAULT_DISPLAY)
        }.getOrNull()
    val mode = runCatching { display?.mode }.getOrNull()
    val w = mode?.physicalWidth?.takeIf { it > 0 } ?: ctx.resources.displayMetrics.widthPixels
    val h = mode?.physicalHeight?.takeIf { it > 0 } ?: ctx.resources.displayMetrics.heightPixels
    val hz = runCatching {
        val mHz = mode?.refreshRate ?: 0f
        val dHz = display?.refreshRate ?: 0f
        (if (mHz > 1f) mHz else dHz).roundToInt().coerceIn(24, 240)
    }.getOrDefault(0)
    return Triple(w.coerceAtLeast(0), h.coerceAtLeast(0), hz)
}

private fun readLocalRamMb(ctx: Context): Pair<Long, Long> {
    val am = runCatching { ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager }.getOrNull()
    if (am != null) {
        val mi = ActivityManager.MemoryInfo()
        runCatching { am.getMemoryInfo(mi) }
        if (mi.totalMem > 0L) {
            val totalMb = mi.totalMem / (1024L * 1024L)
            val availMb = (mi.availMem / (1024L * 1024L)).coerceIn(0L, totalMb)
            return totalMb to availMb
        }
    }
    val procText = runCatching { File("/proc/meminfo").takeIf { it.canRead() }?.readText() }.getOrNull()
    return DeviceSpecsFormatter.parseProcMemInfoMb(procText)
}

private fun readLocalStorageMb(): Pair<Long, Long> = runCatching {
    val stat = StatFs(Environment.getDataDirectory().path)
    val totalMb = stat.totalBytes / (1024L * 1024L)
    val availMb = (stat.availableBytes / (1024L * 1024L)).coerceIn(0L, totalMb.coerceAtLeast(0L))
    totalMb.coerceAtLeast(0L) to availMb
}.getOrDefault(0L to 0L)

private fun readLocalBattery(ctx: Context): Triple<Int, Double?, Boolean> {
    val intent = runCatching {
        ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull() ?: return Triple(-1, null, false)
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val pct = if (level >= 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else -1
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL ||
        plugged != 0
    val tempRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    val tempC = if (tempRaw != Int.MIN_VALUE && tempRaw > -400 && tempRaw < 1200) tempRaw / 10.0 else null
    return Triple(pct, tempC, charging)
}

private fun resolveLocalIpv4Address(): String = runCatching {
    val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
    var fallback = ""
    for (ni in interfaces) {
        if (!ni.isUp || ni.isLoopback || ni.isVirtual) continue
        val name = ni.name.orEmpty().lowercase(Locale.US)
        for (addr in ni.inetAddresses.toList()) {
            if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                val ip = addr.hostAddress.orEmpty()
                if (ip.isBlank()) continue
                if (name.startsWith("wlan") || name.startsWith("eth") || name.startsWith("ap")) {
                    return@runCatching ip
                }
                if (fallback.isEmpty()) fallback = ip
            }
        }
    }
    fallback
}.getOrDefault("")

private fun readSystemProp(key: String): String = runCatching {
    val cls = Class.forName("android.os.SystemProperties")
    val get = cls.getMethod("get", String::class.java, String::class.java)
    (get.invoke(null, key, "") as? String).orEmpty().trim()
}.getOrDefault("")
