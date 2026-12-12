package io.github.lengsukq.opaldesk.settings

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.prefs.*
import io.github.lengsukq.opaldesk.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun DesktopThemeSchemesSection(isZh: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val schemes by DesktopThemeSchemeStore.schemes.collectAsState()
    var editing by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun label(vi: String, en: String) = dexCopy(vi, en)
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { DesktopThemeSchemeStore.hydrate(ctx) } }
    fun run(action: () -> Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { action() }.getOrDefault(false) }
            busy = false
            if (ok) { editing = null; deleting = null }
            Toast.makeText(ctx, if (ok) label("Đã cập nhật gói chủ đề", "Theme scheme updated") else label("Không thể thực hiện thao tác", "Unable to update scheme"), Toast.LENGTH_SHORT).show()
        }
    }
    DexSettingsGroupCard(title = label("Gói chủ đề đã lưu", "Theme schemes"), subtitle = label("Lưu màu nhấn, hình nền, kiểu biểu tượng và kính mờ Thanh ứng dụng", "Save colors, wallpaper, icons and Dock material")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            OpalText(text = "${schemes.size}/${DesktopThemeSchemeStore.LIMIT}", color = OpalPalette.TextSecondary, fontSize = 12.sp)
            OpalButton(label = label("+ Lưu hiện tại", "+ Save current"), compact = true, enabled = !busy && schemes.size < DesktopThemeSchemeStore.LIMIT, onClick = {
                editing = ""; draft = label("Chủ đề ${schemes.size + 1}", "Theme ${schemes.size + 1}")
            })
        }
        AnimatedVisibility(visible = editing == "", enter = fadeIn(tween(140)) + expandVertically(tween(180)), exit = fadeOut(tween(100)) + shrinkVertically(tween(160))) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OpalTextInput(value = draft, onValueChange = { draft = it.take(60) }, placeholder = label("Tên gói chủ đề", "Scheme name"), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OpalButton(label = label("Lưu", "Save"), compact = true, enabled = !busy && draft.isNotBlank(), onClick = { val name = draft; run { DesktopThemeSchemeStore.save(ctx, name) } })
                    OpalButton(label = label("Hủy", "Cancel"), compact = true, filled = false, onClick = { editing = null })
                }
            }
        }
        if (schemes.isEmpty()) OpalText(text = label("Chưa có gói chủ đề nào", "No saved themes"), color = OpalPalette.TextMuted, fontSize = 12.sp)
        schemes.forEach { scheme ->
            key(scheme.id) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(OpalPalette.ChipFill)
                    .border(.7.dp, OpalPalette.BorderHairline, RoundedCornerShape(14.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Box(Modifier.size(48.dp, 36.dp).clip(RoundedCornerShape(8.dp))) {
                            WallpaperPreview(scheme.wallpaperPreset, scheme.themeMode == AppPrefs.THEME_DARK)
                            Box(Modifier.align(Alignment.BottomEnd).padding(4.dp).size(12.dp).clip(RoundedCornerShape(50)).background(scheme.accent.color(scheme.themeMode == AppPrefs.THEME_DARK, scheme.wallpaperPreset)))
                        }
                        Column(Modifier.weight(1f)) {
                            OpalText(text = scheme.name, fontWeight = FontWeight.SemiBold, maxLines = 1, fontSize = 13.sp)
                            OpalText(text = if (scheme.customWallpaper) label("Hình nền tùy chọn", "Custom wallpaper") else label("Hình nền mặc định", "Built-in wallpaper"), fontSize = 10.sp, color = OpalPalette.TextSecondary)
                        }
                        OpalButton(label = label("Áp dụng", "Apply"), compact = true, enabled = !busy, onClick = { run { DesktopThemeSchemeStore.apply(ctx, scheme.id) } })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OpalButton(label = label("Đổi tên", "Rename"), compact = true, filled = false, enabled = !busy, onClick = { editing = scheme.id; draft = scheme.name })
                        OpalButton(label = label("Xóa", "Delete"), compact = true, filled = false, accent = OpalPalette.AccentDanger, enabled = !busy, onClick = { deleting = scheme.id })
                    }
                    AnimatedVisibility(editing == scheme.id) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            OpalTextInput(value = draft, onValueChange = { draft = it.take(60) }, placeholder = label("Tên", "Name"), modifier = Modifier.fillMaxWidth())
                            OpalButton(label = label("Xong", "Done"), compact = true, enabled = !busy && draft.isNotBlank(), onClick = { val name = draft; run { DesktopThemeSchemeStore.rename(ctx, scheme.id, name) } })
                        }
                    }
                    AnimatedVisibility(deleting == scheme.id) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            OpalText(text = label("Xóa gói chủ đề này? Bàn làm việc hiện tại sẽ không bị ảnh hưởng.", "Delete this scheme? The current desktop is unaffected."), fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OpalButton(label = label("Xác nhận xóa", "Delete"), compact = true, accent = OpalPalette.AccentDanger, enabled = !busy, onClick = { run { DesktopThemeSchemeStore.remove(ctx, scheme.id) } })
                                OpalButton(label = label("Hủy", "Cancel"), compact = true, filled = false, onClick = { deleting = null })
                            }
                        }
                    }
                }
            }
        }
    }
}
