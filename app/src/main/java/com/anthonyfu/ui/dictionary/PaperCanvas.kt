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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.Frame
import com.anthonyfu.model.Glyph
import com.anthonyfu.model.GridSettings
import com.anthonyfu.model.GuideStyle
import com.anthonyfu.model.PaperKind
import com.anthonyfu.model.PaperLayout
import com.anthonyfu.model.PaperSheet
import com.anthonyfu.model.SealPlace
import com.anthonyfu.ui.components.drawGlyph
import com.anthonyfu.ui.components.drawGuide
import com.anthonyfu.ui.components.drawSeal
import com.anthonyfu.ui.components.glyphSample
import com.anthonyfu.ui.components.remoteBitmap
import com.anthonyfu.ui.theme.BrushFont
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.Pigment
import kotlinx.coroutines.launch

val ZOOM_RANGE = 0.5f..4f

/** 整張縮到放得下的倍率範圍；版面座標一格為 60。 */
private val FIT_RANGE = 0.3f..1.6f

/** 紙張外圍的留白。 */
private val MARGIN = 14.dp

/** 縮放後紙張的尺寸；scale 為版面座標換算成像素的倍率。 */
private class PaperMetrics(density: Density, layout: PaperLayout, zoom: Float, private val view: Size) {
    val margin = with(density) { MARGIN.toPx() }
    val scale = minOf((view.width - margin * 2) / layout.width, (view.height - margin * 2) / layout.height)
        .coerceIn(FIT_RANGE.start * density.density, FIT_RANGE.endInclusive * density.density) * zoom
    val paper = Size(layout.width * scale, layout.height * scale)

    /** 捲動量以右上角為原點，因為直書從右上角開始讀。 */
    fun limit(scroll: Offset) = Offset(
        scroll.x.coerceIn(0f, maxOf(0f, paper.width + margin * 2 - view.width)),
        scroll.y.coerceIn(0f, maxOf(0f, paper.height + margin * 2 - view.height)),
    )

    /** 紙張左上角；比畫面小時置中，否則從右上角算起。 */
    fun origin(scroll: Offset): Offset {
        val spare = Offset(maxOf(0f, view.width - paper.width - margin * 2) / 2, maxOf(0f, view.height - paper.height - margin * 2) / 2)
        return Offset(view.width - margin - spare.x + scroll.x - paper.width, margin + spare.y - scroll.y)
    }
}

/** 蓋在紙上的一方印章與圖片網址。 */
data class SealImage(val place: SealPlace, val url: String)

/** 把版面畫成一張紙：宣紙朱絲格，或紅紙灑金的春聯。雙指縮放、單指拖曳。 */
@Composable
fun PaperCanvas(
    layout: PaperLayout, glyphs: List<Glyph?>, signature: List<Glyph?>, signatureLengths: List<Int>, seals: List<SealImage>, settings: GridSettings,
    zoom: Float, onZoom: (Float) -> Unit, modifier: Modifier,
) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val written = layout.cells.zip(glyphs) +
        layout.placeSignature(signatureLengths).zip(signature).mapNotNull { (cell, glyph) -> cell?.let { it to glyph } }
    val samples = written.mapNotNull { it.second }.distinct().associateWith { key(it.imageUrl) { glyphSample(it) } }
    val stamps = seals.map { (place, url) -> place.frame to key(url) { remoteBitmap(url) } }
    val flakes = remember(layout) { flakesPath(layout.sheets) }

    var scrollX by rememberSaveable { mutableFloatStateOf(0f) }
    var scrollY by rememberSaveable { mutableFloatStateOf(0f) }
    val currentLayout by rememberUpdatedState(layout)
    val currentZoom by rememberUpdatedState(zoom)
    val zoomTo by rememberUpdatedState(onZoom)
    val scope = rememberCoroutineScope()
    val fling = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val label = stringResource(R.string.grid_filled, settings.paper.label, written.count { it.second != null })

    Canvas(
        modifier.clipToBounds().background(palette.surfaceSunken).semantics { contentDescription = label }
            .pointerInput(Unit) {
                val view = Size(size.width.toFloat(), size.height.toFloat())
                fun moveTo(scroll: Offset, zoom: Float = currentZoom) {
                    val limited = PaperMetrics(this, currentLayout, zoom, view).limit(scroll)
                    scrollX = limited.x
                    scrollY = limited.y
                }
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    scope.launch { fling.stop() }
                    val tracker = VelocityTracker()
                    var wasPinched = false
                    var zoomNow = currentZoom
                    do {
                        val event = awaitPointerEvent()
                        val pan = event.calculatePan()
                        val next = (zoomNow * event.calculateZoom()).coerceIn(ZOOM_RANGE)
                        // 以兩指中心為基準縮放
                        val centroid = event.calculateCentroid(useCurrent = false)
                        val focus = if (centroid.isSpecified()) Offset(view.width - centroid.x, centroid.y) else Offset.Zero
                        val change = next / zoomNow
                        if (change != 1f) zoomTo(next)
                        zoomNow = next
                        moveTo((Offset(scrollX, scrollY) + focus) * change - focus + Offset(pan.x, -pan.y), next)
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
        val metrics = PaperMetrics(this, layout, zoom, size)
        val scale = metrics.scale
        val origin = metrics.origin(metrics.limit(Offset(scrollX, scrollY)))
        val isCouplet = settings.paper == PaperKind.COUPLET

        withTransform({
            translate(origin.x, origin.y)
            scale(scale, scale, Offset.Zero)
        }) {
            for (sheet in layout.sheets) drawRect(if (isCouplet) Pigment.festive else Pigment.sheet, sheet.frame.topLeft, sheet.frame.size)
            if (isCouplet) {
                drawPath(flakes, Pigment.goldLeaf, 0.85f)
                drawHalos(layout)
            } else {
                drawLines(layout, settings, palette.seal)
            }
        }

        if (isCouplet) {
            // 橫批的名稱在上方，直幅在下方
            val style = TextStyle(palette.ink3, (13 * scale).toSp(), fontFamily = BrushFont)
            for ((frame, caption) in layout.sheets) {
                val text = measurer.measure(caption, style)
                val y = if (frame.width > frame.height) frame.y - 11 else frame.bottom + 11
                drawText(text, topLeft = origin + Offset(frame.centerX, y) * scale - Offset(text.size.width / 2f, text.size.height / 2f))
            }
        }

        for ((frame, bitmap) in stamps) {
            if (bitmap == null) continue
            // 線遇到印章要斷開：先用紙的顏色蓋住印章四周的線
            val fit = minOf(frame.width / bitmap.width, frame.height / bitmap.height)
            val halfWidth = bitmap.width * fit / 2 + PaperLayout.SEAL_CLEARANCE
            val halfHeight = bitmap.height * fit / 2 + PaperLayout.SEAL_CLEARANCE
            val cleared = Rect(
                frame.centerX - halfWidth, frame.centerY - halfHeight,
                minOf(frame.centerX + halfWidth, layout.width), frame.centerY + halfHeight, // 不超出紙張
            )
            drawRect(Pigment.sheet, origin + cleared.topLeft * scale, cleared.size * scale)
            drawSeal(bitmap, origin + Offset(frame.centerX, frame.centerY) * scale, frame.size * scale)
        }

        // 字寫在最上層
        for ((cell, glyph) in written) {
            val frame = cell.frame
            val sample = samples[glyph] ?: continue
            drawGlyph(sample, origin + Offset(frame.centerX, frame.centerY) * scale, frame.width * 0.9f * scale, measurer)
        }
    }
}

private val Frame.topLeft get() = Offset(x, y)
private val Frame.size get() = Size(width, height)

private fun flakesPath(sheets: List<PaperSheet>) = Path().apply {
    for (flake in sheets.flatMap { it.flakes }) {
        flake.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x, y) else lineTo(x, y) }
        close()
    }
}

/** 每個字的位置有一圈淡金圓光。 */
private fun DrawScope.drawHalos(layout: PaperLayout) {
    for ((frame) in layout.cells) {
        val center = Offset(frame.centerX, frame.centerY)
        drawCircle(Pigment.goldLeaf, 28f, center, 0.3f)
        drawCircle(Pigment.goldLeaf, 25.5f, center, 0.6f, Stroke(1f))
    }
}

private fun DrawScope.drawLines(layout: PaperLayout, settings: GridSettings, color: Color) {
    if (settings.guide != GuideStyle.NONE) {
        for ((frame) in layout.cells) drawGuide(settings.guide, color.copy(alpha = 0.16f), frame.topLeft, frame.size, 1f)
        val frames = Path() // 合成一條路徑，相鄰兩格重疊的線才不會變深
        for (frame in layout.cells.map { it.frame } + layout.blanks) {
            frames.addRect(Rect(frame.topLeft, frame.size))
        }
        drawPath(frames, color, 0.55f, Stroke(1f))
    }
    for (line in layout.centerLines) {
        drawLine(color, line.topLeft, Offset(line.x, line.bottom), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)), alpha = 0.5f)
    }
}

private fun Offset.isSpecified() = this != Offset.Unspecified
