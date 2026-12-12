package io.github.lengsukq.opaldesk.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.prefs.DesktopChromeAppearance
import io.github.lengsukq.opaldesk.prefs.DesktopThemePrefs
import io.github.lengsukq.opaldesk.ui.*
import kotlin.math.roundToInt
import kotlin.coroutines.coroutineContext

@Composable
internal fun DesktopChromeAppearanceCard(isZh: Boolean, appearance: DesktopChromeAppearance,
    update: ((DesktopChromeAppearance) -> DesktopChromeAppearance) -> Unit,
) {
    DisposableEffect(Unit) {
        onDispose { DesktopThemePrefs.previewChrome(null) }
    }
    DexSettingsGroupCard(title = dexCopy(isZh, "Hiệu ứng cửa sổ & Kính mờ", "窗口动效与玻璃", "Window motion & glass"),
        subtitle = dexCopy(isZh, "Kéo để xem trước trực tiếp, thả tay để tự lưu. Tốc độ hiệu ứng áp dụng từ thao tác cửa sổ kế tiếp.", "拖动实时预览，松开自动保存。动画速度应用于下一次窗口操作。", "Live preview while dragging; release to save. Motion speed applies to the next window action.")) {
        ChromeValue(isZh, dexCopy(isZh, "Tốc độ chuyển động cửa sổ", "窗口动画速度", "Window animation speed"),
            dexCopy(isZh, "Mở, đóng, thu nhỏ, khôi phục, toàn màn hình và bám cạnh. 0% tắt hiệu ứng; hiệu ứng đóng có giới hạn thời gian.", "打开、关闭、最小化、恢复、全屏与吸附。0% 关闭动效；关闭淡出有时长上限。", "Open, close, minimize, restore, fullscreen and snap. 0% turns motion off; close fades are time-limited."),
            appearance.speed, 200, 25,
            preview = { v -> DesktopThemePrefs.previewChrome(v?.let { n -> { a: DesktopChromeAppearance -> a.copy(speed = n) } }) }
        ) { v -> update { it.copy(speed = v) } }
        ChromeValue(isZh, dexCopy(isZh, "Thu nhỏ khi đóng", "关闭时收缩", "Shrink on close"),
            dexCopy(isZh, "Chỉ áp dụng cho cửa sổ nổi. 0% chỉ mờ dần, không ảnh hưởng cửa sổ chia ô, toàn màn hình hoặc Điều phối tác vụ.", "仅普通浮动窗口。0% 仅淡出，不影响分屏、全屏或台前调度。", "Floating windows only. 0% fades without scaling. Tiled, fullscreen and Stage windows never shrink."),
            appearance.shrink, 6, 1,
            preview = { v -> DesktopThemePrefs.previewChrome(v?.let { n -> { a: DesktopChromeAppearance -> a.copy(shrink = n) } }) }
        ) { v -> update { it.copy(shrink = v) } }
        ChromeValue(isZh, dexCopy(isZh, "Độ trong suốt kính mờ", "玻璃通透度", "Glass transparency"),
            dexCopy(isZh, "Thanh trên, trình đơn và thanh tiêu đề. 100% theo chủ đề, 0% nền đặc; máy ít RAM tự dùng nền đặc.", "顶栏、菜单和标题栏。100% 跟随主题，0% 为实色；低内存设备使用实色。", "Menu bar, menus and title bars. 100% uses the theme; 0% is opaque. Low-memory devices use opaque chrome."),
            appearance.glass, 125, 5,
            preview = { v -> DesktopThemePrefs.previewChrome(v?.let { n -> { a: DesktopChromeAppearance -> a.copy(glass = n) } }) }
        ) { v -> update { it.copy(glass = v) } }
        DesktopChromePreview(isZh)
        DexSettingsActionRow(title = dexCopy(isZh, "Khôi phục mặc định 3 mục này", "恢复这三项默认值", "Reset these three controls"),
            subtitle = "100% · 2% · 100%", actionLabel = dexCopy(isZh, "Khôi phục", "恢复", "Reset"),
            onClick = { update { DesktopChromeAppearance() } })
    }
}

@Composable
private fun DesktopChromePreview(isZh: Boolean) {
    val appearance = LocalDesktopChromeAppearance.current
    val colors = LocalOpalColors.current
    val close = remember { Animatable(0f) }
    var run by remember { mutableIntStateOf(0) }
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        close.snapTo(0f)
        val systemScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        val closeDuration = appearance.closeDuration(DesktopMotion.WINDOW_CLOSE, systemScale)
        if (closeDuration == 0) close.snapTo(1f)
        else close.animateTo(1f, tween(closeDuration, easing = DesktopMotion.Ease))
        close.animateTo(0f, tween(appearance.duration(DesktopMotion.WINDOW_RESTORE), easing = DesktopMotion.Ease))
    }
    val shape = RoundedCornerShape(16.dp)
    val fill = Brush.verticalGradient(listOf(
        desktopGlassTint(colors.glassPopoverTop, DesktopGlassPlane.MENU, colors.isDark, true, appearance.glass),
        desktopGlassTint(colors.glassPopoverBottom, DesktopGlassPlane.MENU, colors.isDark, true, appearance.glass)
    ))
    Box(Modifier.fillMaxWidth().height(108.dp).clip(shape).background(
        Brush.linearGradient(listOf(colors.accentBlue.copy(alpha = .72f), colors.bgElevated, colors.accentBlue.copy(alpha = .22f)))
    ).padding(12.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 240.dp).fillMaxWidth().graphicsLayer {
            val scale = 1f - close.value * appearance.shrink / 100f
            scaleX = scale
            scaleY = scale
            alpha = 1f - close.value
        }.clip(shape).background(fill).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OpalText(dexCopy(isZh, "Xem trước cửa sổ", "窗口预览", "Window preview"), fontSize = 13.sp)
            Box(Modifier.fillMaxWidth().height(3.dp).clip(shape).background(colors.accentBlue.copy(alpha = .28f)))
            Box(Modifier.fillMaxWidth(.72f).height(3.dp).clip(shape).background(colors.textSecondary.copy(alpha = .24f)))
        }
    }
    OpalButton(label = dexCopy(isZh, "Xem trước hiệu ứng đóng & khôi phục", "预览关闭与恢复动效", "Preview close and restore"),
        onClick = { run++ }, filled = false, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ChromeValue(isZh: Boolean, title: String, detail: String, value: Int, max: Int, step: Int,
    preview: (Int?) -> Unit, onChange: (Int) -> Unit) {
    var draft by remember(value) { mutableStateOf<Int?>(null) }
    val shown = draft ?: value
    fun snapped(index: Float) = index.roundToInt().coerceIn(0, max / step) * step
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OpalText(title, fontSize = 13.sp, modifier = Modifier.weight(1f))
            OpalText("$shown%", fontSize = 12.sp, color = OpalPalette.TextSecondary)
        }
        OpalText(detail, fontSize = 11.sp, color = OpalPalette.TextSecondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OpalButton(label = "−", filled = false, compact = true, enabled = value > 0, modifier = Modifier.semantics {
                contentDescription = dexCopy(isZh, "Giảm $title", "减小$title", "Decrease $title")
            }, onClick = { onChange((value - step).coerceAtLeast(0)) })
            OpalGlassSlider(value = (value / step).toFloat(), valueRange = 0f..(max / step).toFloat(),
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = title
                    stateDescription = "$shown%"
                },
                onDraft = { draft = it?.let(::snapped); preview(draft) }, onCommit = { onChange(snapped(it)) })
            OpalButton(label = "+", filled = false, compact = true, enabled = value < max, modifier = Modifier.semantics {
                contentDescription = dexCopy(isZh, "Tăng $title", "增加$title", "Increase $title")
            }, onClick = { onChange((value + step).coerceAtMost(max)) })
        }
    }
}
