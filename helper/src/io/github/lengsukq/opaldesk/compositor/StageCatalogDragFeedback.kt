package io.github.lengsukq.opaldesk.compositor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.ui.*

/** Only the floating icon reads every motion sample. Target labels update on target changes. */
@Composable
internal fun BoxScope.StageCatalogDragFeedback(drag: SpotlightDragController, origin: Offset,
    ui: WorkspaceUiState, resolve: (Offset) -> StageCatalogTarget?) {
    val active by remember(drag) { derivedStateOf { drag.item != null } }
    if (!active) return
    val currentResolve by rememberUpdatedState(resolve)
    val target by remember(drag) { derivedStateOf { drag.item?.let { currentResolve(it.position) } } }
    val currentTarget = target
    val density = LocalDensity.current
    val ctx = LocalContext.current
    SideEffect { ui.stage.hoverId = currentTarget?.groupId }
    DisposableEffect(Unit) { onDispose { ui.stage.hoverId = null } }
    val area = currentTarget?.vacancy ?: ui.stage.workArea.takeIf { currentTarget?.groupId == ui.stage.groups?.activeId }
    if (area != null && currentTarget != null) Box(Modifier
        .offset(with(density) { area.left.toDp() }, with(density) { area.top.toDp() })
        .size(with(density) { area.width.toDp() }, with(density) { area.height.toDp() })
        .zIndex(10_090f).clip(OpalShapes.card)
        .background(OpalPalette.AccentBlue.copy(alpha = .07f))
        .border(2.dp, OpalPalette.AccentBlue.copy(alpha = .75f), OpalShapes.card))
    val title by remember(drag) { derivedStateOf { drag.item?.title.orEmpty() } }
    val icon by remember(drag) { derivedStateOf { drag.item?.icon } }
    val label = when {
        currentTarget == null -> OpalLocalePolicy.pick(ctx, vi = "Thả vào nhóm hoặc không gian làm việc", en = "Drop onto a group or workspace")
        currentTarget.vacancy != null -> OpalLocalePolicy.pick(ctx, vi = "Lấp ô chia đôi", en = "Fill split")
        currentTarget.groupId == StageTaskGroups.NEW_GROUP_TARGET -> OpalLocalePolicy.pick(ctx, vi = "Nhóm mới", en = "New group")
        else -> {
            val targetName = ui.stage.groups?.groups?.firstOrNull { it.id == currentTarget.groupId }?.name.orEmpty()
            OpalLocalePolicy.pick(ctx, vi = "Thêm vào $targetName", en = "Add to $targetName")
        }
    }
    Column(Modifier.zIndex(10_091f).graphicsLayer {
        val position = drag.item?.position ?: origin
        translationX = position.x - origin.x - 70.dp.toPx()
        translationY = position.y - origin.y - 42.dp.toPx()
    }.width(140.dp).clip(OpalShapes.card).background(OpalPalette.GlassPopover).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        icon?.let { DesktopStyledAppIcon(it, title, Modifier.size(40.dp)) }
        OpalText(title, fontSize = 11.sp, maxLines = 1)
        OpalText(label, fontSize = 10.sp, color = OpalPalette.TextSecondary, maxLines = 2)
    }
}
