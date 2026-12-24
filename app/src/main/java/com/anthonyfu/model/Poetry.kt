package com.anthonyfu.model

import kotlinx.serialization.Serializable

@Serializable
data class Poem(
    val id: Int,
    val title: String,
    /** 一行一聯，詞曲以段落分行。 */
    val content: String,
    val category: String? = null,
) {
    /** 帶到字典的文字；搜尋列只有一行，去掉換行。 */
    val queryText get() = content.filterNot(Char::isWhitespace)
}

@Serializable
data class Poet(
    val id: Int,
    val name: String,
    val courtesyName: String? = null,
    val pseudonymName: String? = null,
    val description: String? = null,
    val poems: List<Poem> = emptyList(),
) {
    /** 作者的字與號，例如「字太白，號青蓮居士」。 */
    val aliases
        get() = listOfNotNull(courtesyName?.let { "字$it" }, pseudonymName?.let { "號$it" }).joinToString("，")
}

@Serializable
data class Dynasty(
    val id: Int,
    val name: String,
    val description: String? = null,
    val authors: List<Poet> = emptyList(),
)
