package com.anthonyfu.model

import kotlinx.serialization.Serializable

/** 春聯；橫批與四字吉語只有一句，沒有下聯。 */
@Serializable
data class Couplet(
    val id: Int,
    /** 七言春聯、馬年春聯、橫批、吉語等。 */
    val type: String,
    val upper: String,
    val lower: String? = null,
    /** 原本搭配的橫批。 */
    val banner: String? = null,
    val note: String? = null,
) {
    /** 橫批：先用選的，沒有選就用這副春聯原本搭配的；只有一句的不加。 */
    fun bannerWith(chosen: String?) = if (lower == null) "" else chosen ?: banner.orEmpty()

    /** 帶到字典的文字；順序與春聯紙上的格子相同：上聯、下聯、橫批。 */
    fun queryText(chosen: String?) = upper + lower.orEmpty() + bannerWith(chosen)

    /** 放得下這副春聯的紙。 */
    fun paper(settings: GridSettings, chosen: String?): GridSettings {
        val banner = bannerWith(chosen)
        val paper = settings.copy(paper = PaperKind.COUPLET)
        return when {
            lower == null -> paper.copy(couplet = CoupletKind.FOUR, strips = 1)
            banner.isEmpty() -> paper.copy(couplet = CoupletKind.PAIR)
            else -> paper.copy(
                couplet = CoupletKind.TRIPLE,
                banner = if (banner.length == BannerLength.SEVEN.count) BannerLength.SEVEN else BannerLength.FOUR,
            )
        }
    }

    companion object {
        /** 這個類別的，可以搭配其他春聯。 */
        const val BANNER_TYPE = "橫批"
    }
}
