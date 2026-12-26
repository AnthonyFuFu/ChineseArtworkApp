package com.anthonyfu.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaperLayoutTest {
    private val couplet = GridSettings(paper = PaperKind.COUPLET)

    private fun assertInside(layout: PaperLayout) {
        for (frame in layout.sheets.map { it.frame } + (layout.cells + layout.signature.flatten()).map { it.frame }) {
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
    fun writesSignatureInBlankRowsWithoutFrame() {
        val signed = GridSettings(signature = true)
        val one = PaperLayout.of(signed)
        assertEquals(28, one.cells.size)
        assertTrue(one.blanks.isEmpty())
        assertEquals("落款 第 1 字", one.signature[0][0].label)
        assertEquals(1, one.centerLines.size)
        assertTrue(one.signature[0].all { it.frame.y >= one.cells.last().frame.bottom })
        assertInside(one)

        val two = PaperLayout.of(signed.copy(signatureLines = SignatureLines.TWO, showsSignatureLine = false))
        val first = two.signature[0][0].frame
        val second = two.signature[1][0].frame
        assertEquals("落款 第 2 行 第 1 字", two.signature[1][0].label)
        assertEquals(listOf(8, 9), two.signature.map { it.size }) // 第一行早一個字結束
        assertTrue(second.right <= first.x) // 由右至左
        assertEquals(first.height / 2, second.y - first.y)
        assertTrue(two.centerLines.isEmpty())
        assertInside(two)
    }

    @Test
    fun startsSecondLineWhereWriterChose() {
        val two = GridSettings(signature = true, signatureLines = SignatureLines.TWO)
        val text = SignatureText.join(listOf(" 丙午桂月 ", "某/某書"))
        assertEquals("丙午桂月/某某書", text)
        assertEquals(listOf("丙午桂月", "某某書"), SignatureText.split(text))
        assertEquals(listOf("", "某"), SignatureText.split(SignatureText.join(listOf("", "某"))))
        assertEquals("丙午", SignatureText.join(listOf("丙午", " ")))
        assertEquals(listOf(4, 3), SignatureText.lengths(text, two))
        assertEquals(listOf(7), SignatureText.lengths(text, two.copy(signatureLines = SignatureLines.ONE)))
        assertTrue(SignatureText.lengths(text, GridSettings()).isEmpty())

        val cells = PaperLayout.of(two).placeSignature(listOf(9, 1))
        assertEquals(null, cells[8]) // 放不下，不會自己流到第二行
        assertEquals("落款 第 2 行 第 1 字", cells[9]?.label)
    }

    @Test
    fun reservesBlankRowsWhenSigning() {
        assertEquals(4, GridSettings(emptyRows = 0).withSignature(true).emptyRows)
        assertEquals(2, GridSettings(rows = 2, emptyRows = 0).withSignature(true).emptyRows)
        assertEquals(6, GridSettings(emptyRows = 6).withSignature(true).emptyRows)
        assertTrue(PaperLayout.of(couplet.copy(signature = true)).signature.isEmpty())
    }

    private fun seals(settings: GridSettings, signed: List<Int> = emptyList(), available: Set<SealKind> = SealKind.entries.toSet()) =
        PaperLayout.of(settings).placeSeals(settings, available, signed).associate { it.kind to it.frame }

    @Test
    fun stampsRightEdgeBetweenCells() {
        val settings = GridSettings(ratio = CellRatio.TALL)
        val cells = PaperLayout.of(settings).cells.map { it.frame }
        val seals = seals(settings)
        assertEquals(setOf(SealKind.OPENING, SealKind.CORNER), seals.keys) // 沒有落款，就沒有落款章與姓名章
        assertEquals(cells[0].right, seals.getValue(SealKind.OPENING).centerX)
        assertEquals(cells[0].bottom, seals.getValue(SealKind.OPENING).centerY)
        assertEquals(cells[5].bottom, seals.getValue(SealKind.CORNER).centerY)
        assertEquals(setOf(SealKind.OPENING), seals(GridSettings(rows = 3, emptyRows = 0)).keys) // 兩方章會在同一點
        assertTrue(seals(GridSettings(stampsSeals = false)).isEmpty())
        assertTrue(seals(couplet).isEmpty())
    }

    @Test
    fun stampsAfterSignatureHalfSealApart() {
        val one = GridSettings(signature = true)
        val last = PaperLayout.of(one).signature[0][2].frame
        val seals = seals(one, listOf(3))
        val studio = seals.getValue(SealKind.STUDIO)
        assertTrue(studio.y > last.bottom)
        assertEquals(last.centerX, studio.centerX)
        assertEquals(studio.height * 1.5f, seals.getValue(SealKind.NAME).y - studio.y)
        assertEquals(studio.y, seals(one, listOf(3), setOf(SealKind.NAME)).getValue(SealKind.NAME).y)
        assertTrue(SealKind.STUDIO !in seals(one, listOf(9))) // 放不下

        val two = one.copy(signatureLines = SignatureLines.TWO)
        val second = PaperLayout.of(two).signature[1]
        assertEquals(second[0].frame.centerX, seals(two, listOf(8, 0)).getValue(SealKind.STUDIO).centerX) // 換到下一行
        assertTrue(seals(two, listOf(2, 3)).getValue(SealKind.STUDIO).y > second[2].frame.y) // 接在第二行的字後面
    }

    @Test
    fun keepsSealsOnPaperWithoutBlankRows() {
        val settings = GridSettings(emptyRows = 0, signature = true, signatureLines = SignatureLines.TWO)
        assertEquals(setOf(SealKind.OPENING, SealKind.CORNER), seals(settings).keys)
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
