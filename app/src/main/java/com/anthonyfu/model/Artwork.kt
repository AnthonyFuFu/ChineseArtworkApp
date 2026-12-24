package com.anthonyfu.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 作品分類，由後端提供；代碼用於封面配色。 */
data class ArtworkCategory(val code: String, val label: String)

/** 藝術品。 */
@Serializable
data class Artwork(
    val id: Int,
    val title: String,
    @SerialName("category") val categoryCode: String,
    val categoryName: String,
    /** 作者或窯口。 */
    val creator: String,
    val era: String? = null,
    val medium: String? = null,
    val dimension: String? = null,
    val collection: String? = null,
    val imageUrl: String? = null,
) {
    val category get() = ArtworkCategory(categoryCode, categoryName)

    /** 媒材（沒有時用尺寸）與典藏地，各佔一行。 */
    val details get() = listOfNotNull(medium ?: dimension, collection?.let { "${it}藏" }).joinToString("\n")
}
