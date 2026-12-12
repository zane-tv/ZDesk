package io.github.lengsukq.opaldesk.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import android.app.ActivityManager
import android.content.Context
import io.github.lengsukq.opaldesk.prefs.DesktopChromeAppearance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import io.github.lengsukq.opaldesk.compositor.DockAppearancePolicy
import io.github.lengsukq.opaldesk.prefs.AppPrefs
import io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs
import io.github.lengsukq.opaldesk.prefs.DesktopAccent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Semantic macOS Liquid Frosted Glass (液态毛玻璃) color tokens supporting:
 * - **Light (浅色, Default)**: translucent frosted pearl glass refracting daylight gradients with crisp dark ink
 * - **Follow System (跟随系统)**: automatically tracks Android system light/dark mode
 * - **Dark (深色)**: translucent smoked-obsidian frosted glass with luminous light ink
 */
@Immutable
data class OpalThemeColors(
    val isDark: Boolean,
    val bgDeep: Color,
    val bgElevated: Color,
    val glassSurface: Color,
    val glassPopover: Color,
    val glassMenuBarTop: Color,
    val glassMenuBarBottom: Color,
    val glassDockTop: Color,
    val glassDockBottom: Color,
    val glassRimTop: Color,
    val glassRimMid: Color,
    val glassRimBottom: Color,
    val glassSpecularTop: Color,
    val glassShadowColor: Color,
    val glassPopoverTop: Color,
    val glassPopoverBottom: Color,
    val glassHeaderFocused: Color,
    val glassHeaderUnfocused: Color,
    val windowCanvasBg: Color,
    val borderSubtle: Color,
    val borderHairline: Color,
    val borderFocused: Color,
    val chipFill: Color,
    val chipActiveFill: Color,
    val dividerColor: Color,
    val inputBg: Color,
    val segmentedTrack: Color,
    val segmentedSelected: Color,
    val segmentedSelectedBorder: Color,
    val switchTrackOff: Color,
    val scrimColor: Color,
    val trackpadDeckBg: Color,
    val trackpadPadBg: Color,
    val trackpadButtonBg: Color,
    val accentBlue: Color,
    val accentCyan: Color,
    val accentEmerald: Color,
    val accentAmber: Color,
    val accentDanger: Color,
    val trafficInactive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
)

private val LightOpalColors = OpalThemeColors(
    isDark = false,
    bgDeep = Color(0xFFE9EEF7),
    bgElevated = Color(0xFFF4F7FC),
    glassSurface = Color(0xF5FFFFFF),
    glassPopover = Color(0xF5F8FAFE),
    glassMenuBarTop = Color(0x9CFFFFFF),
    glassMenuBarBottom = Color(0x78E6EFFD),
    glassDockTop = Color(0x9CFFFFFF),
    glassDockBottom = Color(0x70E5EEFC),
    glassRimTop = Color(0xFFFFFFFF),
    glassRimMid = Color(0xB4FFFFFF),
    glassRimBottom = Color(0x6694A3B8),
    glassSpecularTop = Color(0xA6FFFFFF),
    glassShadowColor = Color(0x30172A4D),
    glassPopoverTop = Color(0xDAFFFFFF),
    glassPopoverBottom = Color(0xC2EAF1FD),
    glassHeaderFocused = Color(0xFFF2F5FA),
    glassHeaderUnfocused = Color(0xFFEAEFF7),
    windowCanvasBg = Color(0xFFF8FAFE),
    borderSubtle = Color(0x2A0F172A),
    borderHairline = Color(0x180F172A),
    borderFocused = Color(0x4D2563EB),
    chipFill = Color(0x140F172A),
    chipActiveFill = Color(0x242563EB),
    dividerColor = Color(0x220F172A),
    inputBg = Color(0xA4FFFFFF),
    segmentedTrack = Color(0x160F172A),
    segmentedSelected = Color(0xECFFFFFF),
    segmentedSelectedBorder = Color(0x2E2563EB),
    switchTrackOff = Color(0x3A0F172A),
    scrimColor = Color(0x6E0A1120),
    trackpadDeckBg = Color(0xFFDCE7F7),
    trackpadPadBg = Color(0x9CFFFFFF),
    trackpadButtonBg = Color(0xAAFFFFFF),
    accentBlue = Color(0xFF2563EB),
    accentCyan = Color(0xFF0284C7),
    accentEmerald = Color(0xFF16A34A),
    accentAmber = Color(0xFFD97706),
    accentDanger = Color(0xFFDC2626),
    trafficInactive = Color(0xFFC2C8D4),
    textPrimary = Color(0xFF0B1324),
    textSecondary = Color(0xFF3A4B68),
    textMuted = Color(0xFF5D6F8A),
)

private val DarkOpalColors = OpalThemeColors(
    isDark = true,
    bgDeep = Color(0xFF0A0F1A),
    bgElevated = Color(0xFF121A2B),
    glassSurface = Color(0xF0151E31),
    glassPopover = Color(0xF2111828),
    glassMenuBarTop = Color(0x960D1528),
    glassMenuBarBottom = Color(0x7C070C18),
    glassDockTop = Color(0x8C182540),
    glassDockBottom = Color(0x940B1120),
    glassRimTop = Color(0x88DBEAFE),
    glassRimMid = Color(0x4093C5FD),
    glassRimBottom = Color(0x2460A5FA),
    glassSpecularTop = Color(0x38DBEAFE),
    glassShadowColor = Color(0xAA02050C),
    glassPopoverTop = Color(0xD4162138),
    glassPopoverBottom = Color(0xDE0C1220),
    glassHeaderFocused = Color(0xFF162034),
    glassHeaderUnfocused = Color(0xFF101726),
    windowCanvasBg = Color(0xFF0D1322),
    borderSubtle = Color(0x3893C5FD),
    borderHairline = Color(0x2293C5FD),
    borderFocused = Color(0x6660A5FA),
    chipFill = Color(0x1C93C5FD),
    chipActiveFill = Color(0x3060A5FA),
    dividerColor = Color(0x2C93C5FD),
    inputBg = Color(0x76070B14),
    segmentedTrack = Color(0x6E070B14),
    segmentedSelected = Color(0xD622304C),
    segmentedSelectedBorder = Color(0x5293C5FD),
    switchTrackOff = Color(0xFF28344B),
    scrimColor = Color(0xD403060E),
    trackpadDeckBg = Color(0xFF080D18),
    trackpadPadBg = Color(0x8E10192C),
    trackpadButtonBg = Color(0x9A16223A),
    accentBlue = Color(0xFF60A5FA),
    accentCyan = Color(0xFF38BDF8),
    accentEmerald = Color(0xFF34D399),
    accentAmber = Color(0xFFFBBF24),
    accentDanger = Color(0xFFF87171),
    trafficInactive = Color(0xFF475569),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFB8C6DE),
    textMuted = Color(0xFF8395B4),
)

internal fun defaultOpalColors(dark: Boolean): OpalThemeColors = if (dark) DarkOpalColors else LightOpalColors

val LocalOpalColors = staticCompositionLocalOf { LightOpalColors }
internal val LocalDesktopChromeAppearance = compositionLocalOf { DesktopChromeAppearance() }

/**
 * Root theme provider subscribing live to [AppPrefs.themeModeFlow] so switching between
 * Frosted White Glass (简白大玻璃), Follow System (跟随系统), and Dark Mode (暗色模式) updates
 * the Console, Local Desktop, External Monitor Presentation, and Trackpad in instant lockstep.
 */
@Composable
fun OpalTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    AppPrefs.hydrateFlows(ctx)
    val themeMode by AppPrefs.themeModeFlow.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppPrefs.THEME_DARK -> true
        AppPrefs.THEME_SYSTEM -> systemDark
        else -> false
    }
    val base = defaultOpalColors(isDark)
    val customization by remember(ctx) { DesktopThemePrefs.observe(ctx) }.collectAsState()
    val wallpaperPreset by AppPrefs.wallpaperPresetFlow.collectAsState()
    val wallpaperPath by AppPrefs.customWallpaperPathFlow.collectAsState()
    val extracted by produceState<DesktopAccent?>(null, wallpaperPath, customization.accent) {
        value = if (customization.accent == DesktopAccent.WALLPAPER && wallpaperPath.isNotBlank()) {
            withContext(Dispatchers.IO) { runCatching { DesktopAccent.fromWallpaper(wallpaperPath) }.getOrNull() }
        } else null
    }
    val accent by animateColorAsState((extracted ?: customization.accent).color(isDark, wallpaperPreset), tween(200), label = "desktopAccent")
    val colors = if (customization.accent == DesktopAccent.DEFAULT && accent == base.accentBlue) base else base.copy(
        accentBlue = accent,
        chipActiveFill = accent.copy(alpha = if (isDark) 0.24f else 0.15f),
    )
    val lowRam = remember(ctx) { (ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true }
    val preview by DesktopThemePrefs.chromePreviewFlow.collectAsState()
    val selectedChrome = preview ?: customization.chrome
    val chrome = if (lowRam) selectedChrome.copy(glass = 0) else selectedChrome
    CompositionLocalProvider(LocalOpalColors provides colors, LocalDesktopIconStyle provides customization.iconStyle,
        LocalDesktopChromeAppearance provides chrome) {
        content()
    }
}

object OpalPalette {
    val isDark: Boolean @Composable get() = LocalOpalColors.current.isDark
    val BgDeep: Color @Composable get() = LocalOpalColors.current.bgDeep
    val BgElevated: Color @Composable get() = LocalOpalColors.current.bgElevated
    val GlassSurface: Color @Composable get() = LocalOpalColors.current.glassSurface
    val GlassPopover: Color @Composable get() = LocalOpalColors.current.glassPopover
    val GlassHeaderFocused: Color @Composable get() = LocalOpalColors.current.glassHeaderFocused
    val GlassHeaderUnfocused: Color @Composable get() = LocalOpalColors.current.glassHeaderUnfocused
    val WindowCanvasBg: Color @Composable get() = LocalOpalColors.current.windowCanvasBg

    val BorderSubtle: Color @Composable get() = LocalOpalColors.current.borderSubtle
    val BorderHairline: Color @Composable get() = LocalOpalColors.current.borderHairline
    val BorderFocused: Color @Composable get() = LocalOpalColors.current.borderFocused
    val ChipFill: Color @Composable get() = LocalOpalColors.current.chipFill
    val ChipActiveFill: Color @Composable get() = LocalOpalColors.current.chipActiveFill
    val DividerColor: Color @Composable get() = LocalOpalColors.current.dividerColor
    val ScrimColor: Color @Composable get() = LocalOpalColors.current.scrimColor
    val TrackpadDeckBg: Color @Composable get() = LocalOpalColors.current.trackpadDeckBg
    val TrackpadPadBg: Color @Composable get() = LocalOpalColors.current.trackpadPadBg
    val TrackpadButtonBg: Color @Composable get() = LocalOpalColors.current.trackpadButtonBg

    val AccentBlue: Color @Composable get() = LocalOpalColors.current.accentBlue
    val AccentCyan: Color @Composable get() = LocalOpalColors.current.accentCyan
    val AccentEmerald: Color @Composable get() = LocalOpalColors.current.accentEmerald
    val AccentAmber: Color @Composable get() = LocalOpalColors.current.accentAmber
    val AccentDanger: Color @Composable get() = LocalOpalColors.current.accentDanger

    val TrafficRed = Color(0xFFFF5F57)
    val TrafficRedBorder = Color(0xFFE0443E)
    val TrafficYellow = Color(0xFFFEBC2E)
    val TrafficYellowBorder = Color(0xFFD89E24)
    val TrafficGreen = Color(0xFF28C840)
    val TrafficGreenBorder = Color(0xFF1AAB29)
    val TrafficInactive: Color @Composable get() = LocalOpalColors.current.trafficInactive

    val TextPrimary: Color @Composable get() = LocalOpalColors.current.textPrimary
    val TextSecondary: Color @Composable get() = LocalOpalColors.current.textSecondary
    val TextMuted: Color @Composable get() = LocalOpalColors.current.textMuted

    val LiquidDockFill: Brush
        @Composable get() {
            val c = LocalOpalColors.current
            return Brush.verticalGradient(listOf(c.glassDockTop, c.glassDockBottom))
        }

    @Composable
    fun dockGlassFill(opacity: Float): Brush {
        val c = LocalOpalColors.current
        val topAlpha = DockAppearancePolicy.scaleGlassAlpha(c.glassDockTop.alpha, opacity)
        val bottomAlpha = DockAppearancePolicy.scaleGlassAlpha(c.glassDockBottom.alpha, opacity)
        return Brush.verticalGradient(
            listOf(
                c.glassDockTop.copy(alpha = topAlpha),
                c.glassDockBottom.copy(alpha = bottomAlpha),
            ),
        )
    }

    @Composable
    fun dockGlassRim(opacity: Float): Brush {
        val c = LocalOpalColors.current
        val scale = DockAppearancePolicy.rimAndEffectScale(opacity)
        return Brush.verticalGradient(
            listOf(
                c.glassRimTop.copy(alpha = (c.glassRimTop.alpha * scale).coerceIn(0f, 1f)),
                c.glassRimMid.copy(alpha = (c.glassRimMid.alpha * scale).coerceIn(0f, 1f)),
                c.glassRimBottom.copy(alpha = (c.glassRimBottom.alpha * scale).coerceIn(0f, 1f)),
            ),
        )
    }

    val LiquidGlassRim: Brush
        @Composable get() {
            val c = LocalOpalColors.current
            return if (c.isDark) {
                Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.42f),
                    0.34f to Color.White.copy(alpha = 0.14f),
                    0.68f to Color.White.copy(alpha = 0.04f),
                    1.0f to Color.White.copy(alpha = 0.20f),
                )
            } else {
                Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.94f),
                    0.34f to Color.White.copy(alpha = 0.46f),
                    0.68f to Color(0x2694A3B8),
                    1.0f to Color.White.copy(alpha = 0.54f),
                )
            }
        }

    val LiquidPopoverFill: Brush
        @Composable get() {
            val c = LocalOpalColors.current
            return Brush.verticalGradient(listOf(c.glassPopoverTop, c.glassPopoverBottom))
        }

    /** 100% opaque elevated surface for high-legibility panels (e.g. DeX Control Center over busy app windows). */
    val SolidPopoverFill: Brush
        @Composable get() {
            val c = LocalOpalColors.current
            return if (c.isDark) {
                Brush.verticalGradient(listOf(Color(0xF6162136), Color(0xF80D1424)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xF8F2F6FC)))
            }
        }

    val SolidPopoverRim: Brush
        @Composable get() {
            val c = LocalOpalColors.current
            return if (c.isDark) {
                Brush.verticalGradient(listOf(Color(0x7093C5FD), Color(0x2E3B82F6)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFCBD5E1)))
            }
        }

    val MenuBarFill: Brush
        @Composable get() {
            val c = LocalOpalColors.current
            return Brush.verticalGradient(listOf(c.glassMenuBarTop, c.glassMenuBarBottom))
        }
}
