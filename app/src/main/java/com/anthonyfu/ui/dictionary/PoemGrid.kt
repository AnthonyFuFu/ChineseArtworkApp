package com.anthonyfu.ui.dictionary

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.Glyph
import com.anthonyfu.model.GridSettings
import com.anthonyfu.ui.components.drawFrame
import com.anthonyfu.ui.components.drawGlyph
import com.anthonyfu.ui.components.drawGuide
import com.anthonyfu.ui.components.glyphSample
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.Pigment
import kotlinx.coroutines.launch

private const val MIN_SCALE = 0.5f
private const val MAX_SCALE = 3f

/** 紙張外圍的留白，以及紙張邊緣到格子的距離。 */
private val MARGIN = 16.dp
private val BORDER = 12.dp
private val CELL = 60.dp

/** 縮放後紙張與格子的尺寸。 */
private class GridMetrics(density: Density, settings: GridSettings, scale: Float, private val view: Size) {
    val margin = with(density) { MARGIN.toPx() }
    val border = with(density) { BORDER.toPx() }
    val cell = with(density) { CELL.toPx() * scale }.let { Size(it, it * settings.ratio.height) }
    val sheet = Size(cell.width * settings.columns + border * 2, cell.height * settings.rows + border * 2)

    /** 捲動量以右上角為原點，因為直書從右上角開始讀。 */
    fun limit(scroll: Offset) = Offset(
        scroll.x.coerceIn(0f, maxOf(0f, sheet.width + margin * 2 - view.width)),
        scroll.y.coerceIn(0f, maxOf(0f, sheet.height + margin * 2 - view.height)),
    )
}

/** 宣紙上的朱絲格：直書由右至左，雙指縮放、單指拖曳。 */
@Composable
fun PoemGrid(glyphs: List<Glyph?>, settings: GridSettings, modifier: Modifier) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val samples = glyphs.take(settings.capacity).filterNotNull().distinct()
        .associateWith { key(it.imageUrl) { glyphSample(it) } }

    var scale by rememberSaveable { mutableFloatStateOf(1f) }
    var scrollX by rememberSaveable { mutableFloatStateOf(0f) }
    var scrollY by rememberSaveable { mutableFloatStateOf(0f) }
    val currentSettings by rememberUpdatedState(settings)
    val scope = rememberCoroutineScope()
    val fling = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val label = stringResource(R.string.grid_filled, glyphs.count { it != null })

    Canvas(
        modifier.clipToBounds().background(palette.surfaceSunken).semantics { contentDescription = label }
            .pointerInput(Unit) {
                val view = Size(size.width.toFloat(), size.height.toFloat())
                fun moveTo(scroll: Offset) {
                    val limited = GridMetrics(this, currentSettings, scale, view).limit(scroll)
                    scrollX = limited.x
                    scrollY = limited.y
                }
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    scope.launch { fling.stop() }
                    val tracker = VelocityTracker()
                    var wasPinched = false
                    do {
                        val event = awaitPointerEvent()
                        val pan = event.calculatePan()
                        val next = (scale * event.calculateZoom()).coerceIn(MIN_SCALE, MAX_SCALE)
                        // 以兩指中心為基準縮放
                        val centroid = event.calculateCentroid(useCurrent = false)
                        val focus = if (centroid.isSpecified()) Offset(view.width - centroid.x, centroid.y) else Offset.Zero
                        val change = next / scale
                        scale = next
                        moveTo((Offset(scrollX, scrollY) + focus) * change - focus + Offset(pan.x, -pan.y))
                        if (event.changes.size > 1) wasPinched = true
                        event.changes.first().let { tracker.addPosition(it.uptimeMillis, it.position) }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    } while (event.changes.any { it.pressed })
                    if (!wasPinched) {
                        val velocity = tracker.calculateVelocity()
                        scope.launch {
                            fling.snapTo(Offset(scrollX, scrollY))
                            fling.animateDecay(Offset(velocity.x, -velocity.y), splineBasedDecay(this@pointerInput)) { moveTo(value) }
                        }
                    }
                }
            },
    ) {
        val metrics = GridMetrics(this, settings, scale, size)
        val scroll = metrics.limit(Offset(scrollX, scrollY))
        // 比畫面窄時置中，否則從右上角算起
        val spare = maxOf(0f, size.width - metrics.sheet.width - metrics.margin * 2) / 2
        val right = size.width - metrics.margin - spare + scroll.x
        val top = metrics.margin - scroll.y
        drawRect(Pigment.sheet, Offset(right - metrics.sheet.width, top), metrics.sheet)

        val line = palette.seal.copy(alpha = 0.55f)
        val guide = palette.seal.copy(alpha = 0.16f)
        val stroke = 1.dp.toPx()
        val cell = metrics.cell
        for (column in 0 until settings.columns) {
            val x = right - metrics.border - cell.width * (column + 1)
            if (x > size.width || x + cell.width < 0) continue
            val filled = settings.filledRows(column)
            for (row in 0 until filled) {
                val y = top + metrics.border + cell.height * row
                if (y > size.height || y + cell.height < 0) continue
                drawGuide(settings.guide, guide, Offset(x, y), cell)
                samples[glyphs.getOrNull(column * settings.rows + row)]?.let {
                    drawGlyph(it, Offset(x + cell.width / 2, y + cell.height / 2), cell.width * 0.9f, measurer)
                }
                drawFrame(line, stroke, Offset(x, y), Size(cell.width + stroke, cell.height + stroke))
            }
            if (filled < settings.rows) {
                val blank = Size(cell.width + stroke, cell.height * (settings.rows - filled) + stroke)
                drawFrame(line, stroke, Offset(x, top + metrics.border + cell.height * filled), blank)
            }
        }
    }
}

private fun Offset.isSpecified() = this != Offset.Unspecified
