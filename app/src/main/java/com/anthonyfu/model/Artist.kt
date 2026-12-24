package com.anthonyfu.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ArtistPeriod(val label: String) {
    @SerialName("ancient") ANCIENT("古代"),
    @SerialName("modern") MODERN("近現代"),
    @SerialName("contemporary") CONTEMPORARY("當代"),
}

/** 藝術家。 */
@Serializable
data class Artist(
    val id: Int,
    val name: String,
    val period: ArtistPeriod,
    /** 朝代與生卒年。 */
    val era: String? = null,
    val field: String? = null,
    val bio: String? = null,
    val works: List<String> = emptyList(),
    val imageUrl: String? = null,
)
