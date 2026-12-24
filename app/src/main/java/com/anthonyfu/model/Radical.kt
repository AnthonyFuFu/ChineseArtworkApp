package com.anthonyfu.model

import kotlinx.serialization.Serializable

/** 同一「部首外筆畫數」的字。 */
@Serializable
data class CharacterGroup(val strokes: Int, val characters: List<String>) {
    val label get() = if (strokes == 0) "部首本字" else "加 $strokes 畫"
}

/** 康熙部首與字典收錄的所屬字；後端已按康熙部首順序排列。 */
@Serializable
data class Radical(
    val radical: String,
    /** 作偏旁時的變形，例如 水 → 氵；沒有則為空字串。 */
    val variants: String = "",
    val strokes: Int,
    val groups: List<CharacterGroup> = emptyList(),
) {
    val count get() = groups.sumOf { it.characters.size }

    /** 是否為這個部首本身、它的變形，或所屬的字。 */
    operator fun contains(character: String) =
        radical == character || character in variants || groups.any { character in it.characters }
}

/** 筆畫數的中文標題，例如「十二畫」。 */
fun strokeLabel(strokes: Int): String {
    val digits = listOf("", "一", "二", "三", "四", "五", "六", "七", "八", "九")
    return (if (strokes >= 10) "十" else "") + digits[strokes % 10] + "畫"
}
