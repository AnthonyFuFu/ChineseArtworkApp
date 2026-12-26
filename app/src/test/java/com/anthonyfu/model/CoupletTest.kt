package com.anthonyfu.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CoupletTest {
    private val couplet = Couplet(1, "七言春聯", "天增歲月人增壽", "春滿乾坤福滿門")
    private val phrase = Couplet(2, "橫批", "三陽開泰")
    private val matched = Couplet(3, "馬年春聯", "黃鶯婉囀迎豐歲", "金馬奔騰耀眾星", "金曲金鐘金馬讚", "台灣")

    private fun search(type: String?, text: String) =
        SiteSearch(text).couplets(listOf(couplet, phrase, matched), type).map { it.id }

    @Test
    fun findsByTypeAndEveryTerm() {
        assertEquals(listOf(1, 2, 3), search(null, ""))
        assertEquals(listOf(2), search("橫批", ""))
        assertEquals(listOf(1), search(null, " 福　歲月 "))
        assertEquals(listOf(3), search(null, "臺"))
        assertEquals(emptyList<Int>(), search("橫批", "福"))
    }

    @Test
    fun prefersChosenBannerExceptForSinglePhrases() {
        assertEquals("", couplet.bannerWith(null))
        assertEquals("三陽開泰", couplet.bannerWith("三陽開泰"))
        assertEquals("金曲金鐘金馬讚", matched.bannerWith(null))
        assertEquals("三陽開泰", matched.bannerWith("三陽開泰"))
        assertEquals("", phrase.bannerWith("國泰民安"))
    }

    @Test
    fun picksPaperThatFitsEveryCharacter() {
        for ((item, chosen) in listOf(couplet to null, couplet to "三陽開泰", matched to null, phrase to null)) {
            assertEquals(item.queryText(chosen).length, PaperLayout.of(item.paper(GridSettings(), chosen)).cells.size)
        }
    }
}
