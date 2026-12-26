package com.anthonyfu.model

import com.anthonyfu.model.AliasGroup.Alias
import org.junit.Assert.assertEquals
import org.junit.Test

class AliasGroupTest {
    private val groups = listOf(
        AliasGroup("一月", "一月", listOf(Alias("孟春"), Alias("元月"))),
        AliasGroup("七月", "七月初七", listOf(Alias("乞巧", "女子向織女祈求技巧"), Alias("七夕"))),
    )

    private fun search(text: String) = SiteSearch(text).aliases(groups).map { group -> group.title to group.names.map { it.name } }

    @Test
    fun searchesNamesNotesAndTime() {
        assertEquals(listOf("一月" to listOf("孟春")), search("春"))
        assertEquals(listOf("七月初七" to listOf("乞巧")), search("織女"))
        assertEquals(listOf("七月初七" to listOf("乞巧", "七夕")), search("七月初七"))
        assertEquals(listOf("一月" to listOf("元月")), search(" 一月　元 "))
        assertEquals(emptyList<Any>(), search("雪"))
    }
}
