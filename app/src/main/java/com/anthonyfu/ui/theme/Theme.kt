package com.anthonyfu.ui.theme

import androidx.compose.foundation.background
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.anthonyfu.AppState
import com.anthonyfu.R

val LocalPalette = compositionLocalOf { Palette() }
val LocalApp = staticCompositionLocalOf<AppState> { error("AppState 尚未提供") }

/** 書法字體：Noto Serif TC。 */
val BrushFont = FontFamily(
    Font(R.font.noto_serif_tc_medium, FontWeight.Medium),
    Font(R.font.noto_serif_tc_bold, FontWeight.Bold),
    Font(R.font.noto_serif_tc_black, FontWeight.Black),
)

object ArtText {
    val title = TextStyle(fontFamily = BrushFont, fontWeight = FontWeight.Black, fontSize = 27.sp, lineHeight = 1.3.em, letterSpacing = 0.05.em)
    val brush = TextStyle(fontFamily = BrushFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 1.35.em)
    val body = TextStyle(fontSize = 15.sp, lineHeight = 1.6.em)
    val caption = TextStyle(fontSize = 13.sp, lineHeight = 1.45.em)
    val link = TextStyle(fontSize = 15.sp, lineHeight = 1.4.em, fontWeight = FontWeight.Bold)
}

/** 印章、字帖、格子裡的字跟著格子走，不隨系統字級放大。 */
@Composable
fun fixedBrush(size: Dp, weight: FontWeight = FontWeight.Bold): TextStyle {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    return TextStyle(fontFamily = BrushFont, fontWeight = weight, fontSize = fontSize, lineHeight = 1.2.em)
}

@Composable
fun ArtTheme(palette: Palette, content: @Composable () -> Unit) {
    val base = if (palette.isDark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = palette.seal, onPrimary = palette.onSeal, error = palette.danger,
            background = palette.paper, onBackground = palette.ink,
            surface = palette.surface, onSurface = palette.ink, onSurfaceVariant = palette.ink3,
            surfaceContainerLow = palette.surface, surfaceContainer = palette.surface,
            outline = palette.ink3, surfaceTint = Color.Transparent,
        ),
    ) {
        CompositionLocalProvider(
            LocalPalette provides palette,
            LocalContentColor provides palette.ink,
            LocalTextStyle provides ArtText.body,
            content = content,
        )
    }
}

/** 橢圓光暈：中心最濃，到邊緣淡出。位置與半徑都是相對於畫面的比例。 */
private fun DrawScope.glow(color: Color, x: Float, y: Float, radiusX: Float, radiusY: Float) {
    val center = Offset(size.width * x, size.height * y)
    val radius = size.width * radiusX
    if (radius <= 0) return
    scale(1f, size.height * radiusY / radius, center) {
        drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center, radius), radius, center)
    }
}

/** 整頁背景：宣紙加三處光暈。 */
fun Modifier.paperBackground(palette: Palette) = drawBehind {
    drawRect(palette.paper)
    glow(palette.seal.copy(alpha = 0.15f), 0.08f, -0.06f, 1.2f, 0.42f)
    glow(palette.glow2.copy(alpha = 0.12f), 1f, 0.12f, 1f, 0.4f)
    glow(palette.glow3.copy(alpha = 0.1f), 0.7f, 1.1f, 1.3f, 0.47f)
}

/** 橫幅背景：深色漸層，右上與左下各一處光暈。 */
fun Modifier.heroBackground(palette: Palette) = drawBehind {
    clipRect {
        drawRect(Brush.linearGradient(listOf(palette.heroFrom, palette.heroTo), Offset.Zero, Offset(size.width, size.height)))
        glow(palette.heroGlow2.copy(alpha = 0.6f), 0.1f, 0.9f, 0.49f, 0.63f)
        glow(palette.heroGlow1.copy(alpha = 0.55f), 0.8f, 0.2f, 0.42f, 0.56f)
    }
}

fun Modifier.sealBackground(palette: Palette) =
    background(Brush.linearGradient(listOf(palette.seal, palette.sealStrong)))
