package com.anthonyfu.ui.dictionary

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.Glyph
import com.anthonyfu.model.GridSettings
import com.anthonyfu.ui.components.GridControls
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.IconAction
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val HALF = 0.6f
private const val FULL = 1f

/** 上下排列時，標題、格子與設定都看得見所需的高度。 */
private val STACKED_HEIGHT = 360.dp

/** 從下方拉出的面板；fraction 為佔畫面高度的比例，內容只使用看得見的高度。 */
@Stable
class GridSheet(val fraction: Animatable<Float, *>, private val maxHeight: Dp, maxWidth: Dp) {
    val visibleHeight get() = maxHeight * fraction.value

    /** 又寬又矮時，格子與設定左右並排。 */
    val isSideBySide = maxWidth >= 600.dp && maxHeight < 700.dp

    /** 展開時的高度；半高放不下就直接全高。 */
    val opened = if (maxHeight * HALF < STACKED_HEIGHT && !(isSideBySide && maxHeight > 420.dp)) FULL else HALF

    /** 放開後停在最近的位置，回傳是否應該收合。 */
    suspend fun settle(velocity: Float): Boolean {
        val target = listOf(0f, opened, FULL).minBy { abs(it - (fraction.value - velocity * 0.15f)) }
        fraction.animateTo(target)
        return target == 0f
    }
}

@Composable
fun rememberGridSheet(maxHeight: Dp, maxWidth: Dp): GridSheet {
    val isOpen = LocalApp.current.router.isGridOpen
    val fraction = remember { Animatable(0f) }
    val sheet = remember(maxHeight, maxWidth) { GridSheet(fraction, maxHeight, maxWidth) }
    LaunchedEffect(isOpen) {
        if (isOpen && fraction.value == 0f) fraction.animateTo(sheet.opened)
        if (!isOpen) fraction.snapTo(0f)
    }
    return sheet
}

/** 集字格面板；拖曳標題列可展開到全高或收合。 */
@Composable
fun BoxScope.GridPanel(glyphs: List<Glyph?>, settings: GridSettings, sheet: GridSheet, onChange: (GridSettings) -> Unit, onClose: () -> Unit) {
    val palette = LocalPalette.current
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    val density = LocalDensity.current
    val fullHeight = with(density) { (sheet.visibleHeight / maxOf(sheet.fraction.value, 0.01f)).toPx() }
    val drag = rememberDraggableState { delta ->
        scope.launch { sheet.fraction.snapTo((sheet.fraction.value - delta / fullHeight).coerceIn(0f, FULL)) }
    }
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(sheet.visibleHeight)
            .shadow(12.dp, shape).background(palette.surface, shape)
            .pointerInput(Unit) {} // 不讓觸控穿到底下的清單
            .padding(horizontal = Gutter),
    ) {
        Row(
            Modifier.fillMaxWidth().draggable(drag, Orientation.Vertical, onDragStopped = { velocity ->
                if (sheet.settle(velocity / fullHeight)) onClose()
            }),
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.grid), Modifier.semantics { heading() }, style = ArtText.brush)
            Text(stringResource(R.string.grid_hint), Modifier.weight(1f), style = ArtText.caption, color = palette.ink3)
            IconAction(R.drawable.ic_close, stringResource(R.string.close_grid), onClick = onClose)
        }
        val overflow = glyphs.size - settings.capacity
        if (overflow > 0) {
            Text(stringResource(R.string.grid_overflow, overflow), Modifier.padding(bottom = 8.dp), style = ArtText.caption, color = palette.seal)
        }
        if (sheet.isSideBySide) {
            Row(Modifier.weight(1f).padding(bottom = 10.dp), Arrangement.spacedBy(16.dp)) {
                PoemGrid(glyphs, settings, Modifier.weight(1f).fillMaxHeight())
                GridControls(settings, Modifier.weight(1f).verticalScroll(rememberScrollState()), onChange)
            }
        } else {
            PoemGrid(glyphs, settings, Modifier.weight(1f).fillMaxWidth())
            GridControls(settings, Modifier.padding(vertical = 10.dp), onChange)
        }
    }
}
