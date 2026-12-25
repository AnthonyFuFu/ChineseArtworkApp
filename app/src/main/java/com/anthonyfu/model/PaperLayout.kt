package com.anthonyfu.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class Point(val x: Float, val y: Float)

data class Frame(val x: Float, val y: Float, val width: Float, val height: Float) {
    val right get() = x + width
    val bottom get() = y + height
    val centerX get() = x + width / 2
    val centerY get() = y + height / 2
}

/** 一個字的位置，例如「第 1 格」「上聯 第 1 字」。 */
data class PaperCell(val frame: Frame, val label: String)

/** 一張紙；春聯才有名稱與灑金（每一片金箔的頂點）。 */
data class PaperSheet(val frame: Frame, val caption: String = "", val flakes: List<List<Point>> = emptyList())

/**
 * 紙張的版面：只算位置，不管怎麼畫。座標單位與螢幕無關，畫面依需要整張縮放。
 * 網站（paper.ts）與 iOS（PaperLayout.swift）使用相同的數字，三邊要一起改。
 */
class PaperLayout private constructor(
    val width: Float,
    val height: Float,
    val sheets: List<PaperSheet>,
    /** 順序即書寫順序。 */
    val cells: List<PaperCell>,
    /** 落款用的空白格。 */
    val blanks: List<Frame> = emptyList(),
    /** 無框時，每一列字的中心虛線；寬度為 0。 */
    val centerLines: List<Frame> = emptyList(),
) {
    companion object {
        /** 一格的寬度。 */
        const val CELL = 60f

        /** 宣紙邊緣到格子的距離。 */
        private const val BORDER = 12f

        /** 春聯紙寬為字距的 1.4 倍，與常見的七言紙（17×104、23×115、32×180 公分）相近。 */
        private const val STRIP = CELL * 1.4f

        /** 天地：上下各留半個字，橫批則是左右。 */
        private const val MARGIN = CELL / 2
        private const val GAP = 24f

        /** 紙張名稱所佔的高度。 */
        private const val CAPTION = 22f

        fun of(settings: GridSettings) = when (settings.paper) {
            PaperKind.GRID -> grid(settings)
            PaperKind.COUPLET -> when (settings.couplet) {
                CoupletKind.TRIPLE -> triple(settings.banner.count)
                CoupletKind.PAIR -> strips(listOf("上聯", "下聯"), 7, GAP * 2)
                CoupletKind.FOUR -> strips((1..settings.strips).map { "第 $it 幅" }, 4, GAP)
            }
        }

        /** 直書由右至左，最左一列的下方可留白。 */
        private fun grid(settings: GridSettings): PaperLayout {
            val cellHeight = CELL * settings.ratio.height
            val width = settings.columns * CELL + BORDER * 2
            val height = settings.rows * cellHeight + BORDER * 2
            val cells = mutableListOf<PaperCell>()
            val blanks = mutableListOf<Frame>()
            val centerLines = mutableListOf<Frame>()
            for (column in 0 until settings.columns) {
                val x = width - BORDER - CELL * (column + 1)
                val filled = if (column == settings.columns - 1) settings.rows - settings.emptyRows else settings.rows
                for (row in 0 until filled) {
                    cells += PaperCell(Frame(x, BORDER + cellHeight * row, CELL, cellHeight), "第 ${cells.size + 1} 格")
                }
                if (settings.guide == GuideStyle.NONE) {
                    if (settings.showsCenterLine && filled > 0) centerLines += Frame(x + CELL / 2, BORDER, 0f, cellHeight * filled)
                } else if (filled < settings.rows) {
                    blanks += Frame(x, BORDER + cellHeight * filled, CELL, cellHeight * (settings.rows - filled))
                }
            }
            return PaperLayout(width, height, listOf(PaperSheet(Frame(0f, 0f, width, height))), cells, blanks, centerLines)
        }

        /** 並排的直幅，第一幅在最右邊。 */
        private fun strips(captions: List<String>, length: Int, gap: Float): PaperLayout {
            val width = captions.size * (STRIP + gap) - gap
            return couplet(width, stripLength(length) + CAPTION, captions.mapIndexed { index, caption ->
                verticalStrip(caption, length, width - STRIP - index * (STRIP + gap), 0f)
            })
        }

        /** 門型：上聯在右、下聯在左，橫批在上方由右至左。 */
        private fun triple(banner: Int): PaperLayout {
            val width = stripLength(banner)
            val top = CAPTION + STRIP + GAP
            return couplet(width, top + stripLength(7) + CAPTION, listOf(
                verticalStrip("上聯", 7, width - STRIP, top),
                verticalStrip("下聯", 7, 0f, top),
                horizontalStrip("橫批", banner, 0f, CAPTION),
            ))
        }

        private class Strip(val caption: String, val frame: Frame, val cells: List<PaperCell>)

        private fun stripLength(length: Int) = length * CELL + MARGIN * 2

        private fun verticalStrip(caption: String, length: Int, x: Float, y: Float) =
            strip(caption, length, Frame(x, y, STRIP, stripLength(length))) { index ->
                Point(x + (STRIP - CELL) / 2, y + MARGIN + CELL * index)
            }

        private fun horizontalStrip(caption: String, length: Int, x: Float, y: Float) =
            strip(caption, length, Frame(x, y, stripLength(length), STRIP)) { index ->
                Point(x + stripLength(length) - MARGIN - CELL * (index + 1), y + (STRIP - CELL) / 2)
            }

        private fun strip(caption: String, length: Int, frame: Frame, origin: (Int) -> Point) =
            Strip(caption, frame, List(length) { index ->
                val (x, y) = origin(index)
                PaperCell(Frame(x, y, CELL, CELL), "$caption 第 ${index + 1} 字")
            })

        private fun couplet(width: Float, height: Float, strips: List<Strip>) = PaperLayout(
            width, height,
            strips.mapIndexed { index, strip -> PaperSheet(strip.frame, strip.caption, goldFlakes(strip.frame, index + 1)) },
            strips.flatMap { it.cells },
        )

        /** 灑金：大小與形狀不規則的金箔碎片。以固定的種子產生，重畫時位置不變。 */
        private fun goldFlakes(frame: Frame, seed: Int): List<List<Point>> {
            var state = seed * 7919L
            fun random(): Float {
                state = state * 16807 % 2147483647
                return state.toFloat() / 2147483647
            }
            val corners = 5
            return List((frame.width * frame.height / 340).roundToInt()) {
                val x = frame.x + 3 + random() * (frame.width - 6)
                val y = frame.y + 3 + random() * (frame.height - 6)
                val size = random()
                val radius = 0.6f + 2.8f * size * size * size // 多數細小，偶爾幾片大的
                List(corners) { corner ->
                    val angle = (corner + random() * 0.8f) / corners * 2 * PI.toFloat()
                    val reach = radius * (0.5f + 0.7f * random())
                    Point(x + cos(angle) * reach, y + sin(angle) * reach)
                }
            }
        }
    }
}
