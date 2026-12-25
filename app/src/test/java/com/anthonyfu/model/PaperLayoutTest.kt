package com.anthonyfu.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaperLayoutTest {
    private val couplet = GridSettings(paper = PaperKind.COUPLET)

    private fun assertInside(layout: PaperLayout) {
        for (frame in layout.sheets.map { it.frame } + layout.cells.map { it.frame }) {
            assertTrue(frame.x >= -0.01f && frame.y >= -0.01f)
            assertTrue(frame.right <= layout.width + 0.01f && frame.bottom <= layout.height + 0.01f)
        }
    }

    @Test
    fun writesGridFromRightToLeftAndLeavesBlankRows() {
        val layout = PaperLayout.of(GridSettings())
        assertEquals(28, layout.cells.size)
        assertEquals("第 28 格", layout.cells.last().label)
        assertTrue(layout.cells[0].frame.x > layout.cells[8].frame.x)
        assertEquals(PaperLayout.CELL * 4, layout.blanks.single().height)
        assertInside(layout)
    }

    @Test
    fun offersCenterLineOnlyWithoutFrame() {
        assertTrue(PaperLayout.of(GridSettings()).centerLines.isEmpty())
        val frameless = GridSettings(guide = GuideStyle.NONE)
        assertEquals(4, PaperLayout.of(frameless).centerLines.size)
        assertTrue(PaperLayout.of(frameless).blanks.isEmpty())
        assertTrue(PaperLayout.of(frameless.copy(showsCenterLine = false)).centerLines.isEmpty())
    }

    @Test
    fun arrangesTripleCoupletLikeGate() {
        for (banner in BannerLength.entries) {
            val layout = PaperLayout.of(couplet.copy(banner = banner))
            val (first, second, top) = layout.sheets
            assertEquals(14 + banner.count, layout.cells.size)
            assertEquals("下聯 第 1 字", layout.cells[7].label)
            assertTrue(first.frame.x > second.frame.right)
            assertTrue(top.frame.bottom < first.frame.y)
            assertTrue(layout.cells[14].frame.x > layout.cells[15].frame.x) // 橫批由右至左
            assertInside(layout)
        }
    }

    @Test
    fun leavesHalfCharacterAboveAndBelow() {
        for (kind in CoupletKind.entries) {
            val layout = PaperLayout.of(couplet.copy(couplet = kind))
            val strip = layout.sheets.first()
            val cells = layout.cells.filter { it.label.startsWith(strip.caption + " ") }
            assertEquals(PaperLayout.CELL / 2, cells.first().frame.y - strip.frame.y, 0.01f)
            assertEquals(PaperLayout.CELL / 2, strip.frame.bottom - cells.last().frame.bottom, 0.01f)
        }
    }

    @Test
    fun laysOutFourCharacterStripsFromRightToLeft() {
        val layout = PaperLayout.of(couplet.copy(couplet = CoupletKind.FOUR, strips = 3))
        assertEquals(12, layout.cells.size)
        assertEquals(listOf("第 1 幅", "第 2 幅", "第 3 幅"), layout.sheets.map { it.caption })
        assertTrue(layout.sheets[0].frame.x > layout.sheets[1].frame.x)
        assertInside(layout)
    }

    @Test
    fun sprinklesSameGoldEveryTime() {
        assertEquals(PaperLayout.of(couplet).sheets, PaperLayout.of(couplet).sheets)
        assertEquals(listOf(119, 119, 74), PaperLayout.of(couplet).sheets.map { it.flakes.size }) // 與網站、iOS 相同
    }
}
