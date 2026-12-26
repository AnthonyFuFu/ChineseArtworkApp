package com.anthonyfu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.anthonyfu.model.Glyph
import com.anthonyfu.model.GuideStyle
import com.anthonyfu.ui.theme.BrushFont
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.Pigment
import com.anthonyfu.ui.theme.fixedBrush
import androidx.compose.ui.text.font.FontWeight

/** 格內的輔助線。 */
fun DrawScope.drawGuide(style: GuideStyle, color: Color, topLeft: Offset = Offset.Zero, area: Size = size, width: Float = 1.dp.toPx()) {
    val fractions = when (style) {
        GuideStyle.CROSS -> listOf(1 / 2f)
        GuideStyle.NINE -> listOf(1 / 3f, 2 / 3f)
        GuideStyle.NONE -> emptyList()
    }
    for (fraction in fractions) {
        val x = topLeft.x + area.width * fraction
        val y = topLeft.y + area.height * fraction
        drawLine(color, Offset(x, topLeft.y), Offset(x, topLeft.y + area.height), width)
        drawLine(color, Offset(topLeft.x, y), Offset(topLeft.x + area.width, y), width)
    }
}

/** 畫在內側的框線。 */
fun DrawScope.drawFrame(color: Color, width: Float, topLeft: Offset = Offset.Zero, area: Size = size) {
    drawRect(color, topLeft + Offset(width / 2, width / 2), Size(area.width - width, area.height - width), style = Stroke(width))
}

/** 一張字帖；下載失敗時以淡墨的字代替。 */
data class GlyphSample(val character: String, val bitmap: ImageBitmap? = null, val hasFailed: Boolean = false)

@Composable
fun glyphSample(glyph: Glyph): GlyphSample {
    val context = LocalContext.current
    val sample by produceState(GlyphSample(glyph.character), glyph) {
        val result = context.imageLoader.execute(ImageRequest.Builder(context).data(glyph.imageUrl).build())
        value = if (result is SuccessResult) {
            GlyphSample(glyph.character, result.image.toBitmap().asImageBitmap())
        } else {
            GlyphSample(glyph.character, hasFailed = true)
        }
    }
    return sample
}

/** 下載圖片；還沒下載好或失敗時為 null。 */
@Composable
fun remoteBitmap(url: String): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, url) {
        val result = context.imageLoader.execute(ImageRequest.Builder(context).data(url).build())
        value = (result as? SuccessResult)?.image?.toBitmap()?.asImageBitmap()
    }
    return bitmap
}

/** 印章：維持長寬比，置中在 area 裡；白底會融入紙張。 */
fun DrawScope.drawSeal(bitmap: ImageBitmap, center: Offset, area: Size) {
    val scale = minOf(area.width / bitmap.width, area.height / bitmap.height)
    val width = bitmap.width * scale
    val height = bitmap.height * scale
    drawImage(
        bitmap,
        dstOffset = IntOffset((center.x - width / 2).toInt(), (center.y - height / 2).toInt()),
        dstSize = IntSize(width.toInt(), height.toInt()),
        blendMode = BlendMode.Multiply,
        filterQuality = FilterQuality.Medium,
    )
}

/** 維持長寬比，置中在邊長 side 的方框內。 */
fun DrawScope.drawGlyph(sample: GlyphSample, center: Offset, side: Float, measurer: TextMeasurer) {
    val bitmap = sample.bitmap
    if (bitmap != null) {
        val scale = side / maxOf(bitmap.width, bitmap.height)
        val width = bitmap.width * scale
        val height = bitmap.height * scale
        drawImage(
            bitmap,
            dstOffset = IntOffset((center.x - width / 2).toInt(), (center.y - height / 2).toInt()),
            dstSize = IntSize(width.toInt(), height.toInt()),
            blendMode = BlendMode.Darken, // 字帖若是白底，取較深的顏色才會透出紙色與格線
            filterQuality = FilterQuality.Medium,
        )
    } else if (sample.hasFailed) {
        val style = TextStyle(Pigment.ink.copy(alpha = 0.2f), (side * 0.8f).toSp(), FontWeight.Bold, fontFamily = BrushFont)
        val text = measurer.measure(sample.character, style)
        drawText(text, topLeft = center - Offset(text.size.width / 2f, text.size.height / 2f))
    }
}

/** 米字格宣紙上的一個字樣。 */
@Composable
fun GlyphTile(glyph: Glyph, modifier: Modifier) {
    val sample = glyphSample(glyph)
    val seal = LocalPalette.current.seal
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        drawRect(Pigment.slip)
        val diagonal = seal.copy(alpha = 0.12f)
        drawLine(diagonal, Offset.Zero, Offset(size.width, size.height), 1.dp.toPx())
        drawLine(diagonal, Offset(size.width, 0f), Offset(0f, size.height), 1.dp.toPx())
        drawGuide(GuideStyle.CROSS, seal.copy(alpha = 0.16f))
        drawGlyph(sample, center, size.minDimension * 0.83f, measurer)
    }
}

/** 朱絲十字格裡的大字，用在字典每一列與部首的標題。 */
@Composable
fun CharacterTile(character: String, size: Dp, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    Box(
        modifier.size(size).clearAndSetSemantics {}.drawBehind {
            drawRect(palette.surfaceMuted)
            drawGuide(GuideStyle.CROSS, palette.seal.copy(alpha = 0.22f))
            drawFrame(palette.seal.copy(alpha = 0.55f), 1.5.dp.toPx())
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(character, style = fixedBrush(size * 0.64f), color = palette.ink)
    }
}
