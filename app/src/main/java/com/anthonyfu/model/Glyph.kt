package com.anthonyfu.model

/** 某個字的一種字形。 */
data class Glyph(
    val character: String,
    /** 書體，例如「小篆」。 */
    val category: String,
    /** 同一個字之內不重複。 */
    val fontName: String,
    /** 字帖圖片。 */
    val imageUrl: String,
) {
    val label get() = "$character $fontName"
}

/** 取出文字中的漢字，保留順序與重複；標點、空白與其他文字略過。 */
fun splitHan(text: String): List<String> = text.codePoints().toArray()
    .filter { Character.UnicodeScript.of(it) == Character.UnicodeScript.HAN }
    .map { String(Character.toChars(it)) }

/** 文字的第一個字；罕用字佔兩個 Char，不能直接用 first()。 */
fun firstCharacter(text: String): String =
    if (text.isEmpty()) "" else text.substring(0, text.offsetByCodePoints(0, 1))
