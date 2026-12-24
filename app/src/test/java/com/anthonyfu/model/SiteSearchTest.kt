package com.anthonyfu.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteSearchTest {
    private val artists = listOf(
        Artist(1, "黃庭堅", ArtistPeriod.ANCIENT, "北宋", bio = "師從蘇軾"),
        Artist(2, "蘇軾", ArtistPeriod.ANCIENT, "北宋"),
        Artist(3, "臺靜農", ArtistPeriod.MODERN, "近現代", bio = "Calligraphy"),
    )

    private fun search(text: String) = SiteSearch(text).artists(artists).map { it.name }

    @Test
    fun putsNameMatchesFirst() = assertEquals(listOf("蘇軾", "黃庭堅"), search("蘇軾"))

    @Test
    fun requiresEveryTerm() {
        assertEquals(listOf("黃庭堅"), search("北宋　黃"))
        assertTrue(search("北宋 齊白石").isEmpty())
    }

    @Test
    fun ignoresCaseAndTaiVariants() {
        assertEquals(listOf("臺靜農"), search("台靜農"))
        assertEquals(listOf("臺靜農"), search("calligraphy"))
    }

    @Test
    fun blankTextFindsNothing() {
        assertTrue(SiteSearch("  ").isEmpty)
        assertTrue(search("  ").isEmpty())
    }

    @Test
    fun searchesArtworkCollection() {
        val artwork = Artwork(1, "早春圖", "painting", "畫作", "郭熙", collection = "國立故宮博物院")
        assertEquals(1, SiteSearch("故宮 早春").artworks(listOf(artwork)).size)
    }
}
