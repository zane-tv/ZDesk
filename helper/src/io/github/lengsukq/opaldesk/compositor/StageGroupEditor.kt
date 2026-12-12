package io.github.lengsukq.opaldesk.compositor

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import io.github.lengsukq.opaldesk.ui.desktopVerticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.ui.*

/** Shared desktop visual language; host owns operations and positioning. */
@Composable
internal fun StageGroupEditor(group: StageTaskGroup, appCount: Int, busy: Boolean,
    canMerge: Boolean, canSave: Boolean, width: Dp, maxHeight: Dp,
    onRename: (String) -> Unit, onMerge: () -> Unit, onSave: () -> Unit,
    onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    fun label(vi: String, en: String) = OpalLocalePolicy.pick(ctx, vi = vi, en = en)
    var draft by remember(group.id, group.name) { mutableStateOf(group.name) }
    val name = draft.trim()
    Column(modifier.width(width).heightIn(max = maxHeight)
        .desktopPanelEntrance(travelDp = 4f)
        .liquidGlassSurface(OpalShapes.panel, fill = OpalPalette.SolidPopoverFill,
            rim = OpalPalette.LiquidGlassRim, elevation = 16.dp)
        .pointerInput(Unit) { detectTapGestures {} }
        .desktopVerticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(40.dp).clip(OpalShapes.control)
                .background(OpalPalette.AccentBlue.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                OpalGlyphIcon(ChromeGlyph.STAGE_MANAGER, size = 22.dp, tint = OpalPalette.AccentBlue)
            }
            Column(Modifier.weight(1f)) {
                OpalText(group.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                OpalText(label("$appCount ứng dụng · Sửa nhóm", "$appCount apps · Edit group"),
                    fontSize = 11.sp, color = OpalPalette.TextSecondary, maxLines = 2)
            }
            OpalGlyphButton(ChromeGlyph.CLOSE, size = 28.dp, onClick = onDismiss)
        }
        Column(Modifier.fillMaxWidth().clip(OpalShapes.card).background(OpalPalette.GlassSurface).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OpalText(label("Tên nhóm", "Group name"), fontSize = 11.sp, color = OpalPalette.TextSecondary)
            OpalTextInput(value = draft, onValueChange = { draft = it.take(60) },
                placeholder = label("Nhập tên", "Enter a name"), modifier = Modifier.fillMaxWidth())
            OpalButton(label = label("Lưu tên", "Save name"), enabled = !busy && name.isNotEmpty() && name != group.name,
                modifier = Modifier.fillMaxWidth(), compact = true, onClick = { onRename(name) })
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StageEditorAction(ChromeGlyph.STAGE_MANAGER, label("Gộp vào nhóm hiện tại", "Merge into current group"),
                if (canMerge) label("Giữ cửa sổ và gộp ứng dụng", "Combine the app windows") else label("Có ứng dụng trùng", "Duplicate apps"), !busy && canMerge, onMerge)
            StageEditorAction(ChromeGlyph.TILE_LEFT, label("Lưu làm bố cục mẫu", "Save layout preset"),
                label("Lưu bố cục cửa sổ của nhóm này", "Keep this group's window layout"), !busy && canSave, onSave)
        }
    }
}

@Composable
private fun StageEditorAction(glyph: ChromeGlyph, title: String, detail: String, enabled: Boolean, onClick: () -> Unit) {
    val tint = if (enabled) OpalPalette.TextPrimary else OpalPalette.TextMuted
    Row(Modifier.fillMaxWidth().clip(OpalShapes.control).background(OpalPalette.ChipFill)
        .then(if (enabled) Modifier.desktopMotionClick(onClick = onClick) else Modifier)
        .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        OpalGlyphIcon(glyph, size = 19.dp, tint = tint)
        Column(Modifier.weight(1f)) {
            OpalText(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tint)
            OpalText(detail, fontSize = 10.sp, color = OpalPalette.TextSecondary)
        }
    }
}
