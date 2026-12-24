package com.anthonyfu.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    @Test
    fun splitsOnlyHanCharacters() {
        assertEquals(listOf("床", "前", "明", "月", "光"), splitHan("床前 明月光，abc 123！"))
        assertEquals(listOf("永", "永"), splitHan("永永"))
        assertEquals(listOf("𠮷"), splitHan("𠮷か"))
        assertEquals("𠮷", firstCharacter("𠮷野"))
        assertEquals("", firstCharacter(""))
    }

    @Test
    fun formatsArticleDate() {
        val article = Article(1, "", "", ArticleType.NEWS, "2023-12-05")
        assertEquals("2023年12月5日", article.formattedDate)
        assertEquals("未定", article.copy(date = "未定").formattedDate)
    }

    @Test
    fun describesArtworkWithAvailableDetails() {
        val artwork = Artwork(1, "", "painting", "畫作", "")
        assertEquals("", artwork.details)
        val measured = artwork.copy(dimension = "20 × 30 cm", collection = "故宮")
        assertEquals("20 × 30 cm\n故宮藏", measured.details)
        assertEquals("絹本\n故宮藏", measured.copy(medium = "絹本").details)
    }

    @Test
    fun joinsPoetAliasesAndPoemLines() {
        val poet = Poet(1, "李白")
        assertEquals("", poet.aliases)
        assertEquals("號青蓮居士", poet.copy(pseudonymName = "青蓮居士").aliases)
        assertEquals("字太白，號青蓮居士", poet.copy(courtesyName = "太白", pseudonymName = "青蓮居士").aliases)
        assertEquals("床前明月光，疑是地上霜。", Poem(1, "", "床前明月光，\n疑是地上霜。").queryText)
    }

    @Test
    fun looksUpRadicals() {
        val water = Radical("水", "氵", 4, listOf(CharacterGroup(3, listOf("江", "池"))))
        assertTrue("江" in water)
        assertTrue("氵" in water)
        assertFalse("山" in water)
        assertEquals(2, water.count)
        assertEquals("加 3 畫", water.groups.first().label)
        assertEquals(listOf("四畫", "十畫", "十七畫"), listOf(4, 10, 17).map(::strokeLabel))
    }

    @Test
    fun leavesBlankRowsInLastColumn() {
        val settings = GridSettings()
        assertEquals(28, settings.capacity)
        assertEquals(8, settings.filledRows(0))
        assertEquals(4, settings.filledRows(3))
        assertEquals(2, settings.withRows(2).emptyRows)
        assertEquals(6, settings.withRows(2).capacity)
    }
}
