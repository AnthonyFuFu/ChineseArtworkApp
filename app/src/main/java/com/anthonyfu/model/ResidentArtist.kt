package com.anthonyfu.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat

/** 駐站藝術家：在後台公開自己的藝術家，會員可以直接傳訊息。 */
@Serializable
data class ResidentArtist(
    val id: Int,
    val name: String,
    val courtesyName: String? = null,
    val pseudonymName: String? = null,
    val bio: String? = null,
    val imageUrl: String? = null,
    val works: List<ResidentWork> = emptyList(),
) {
    /** 「字子墨，號山河居士」；都沒有時為空字串。 */
    val styleNames get() = listOfNotNull(courtesyName?.let { "字$it" }, pseudonymName?.let { "號$it" }).joinToString("，")

    val worksSummary: String
        get() {
            val forSale = works.count { it.sale == WorkSale.AVAILABLE }
            return when {
                works.isEmpty() -> "還沒有展示作品"
                forSale > 0 -> "${works.size} 件作品，$forSale 件販售中"
                else -> "${works.size} 件作品"
            }
        }
}

@Serializable
enum class WorkSale {
    @SerialName("available") AVAILABLE,
    @SerialName("sold") SOLD,
    @SerialName("none") NONE,
}

@Serializable
data class ResidentWork(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val style: String,
    val dimension: String? = null,
    val year: Int? = null,
    /** 新臺幣；沒有在販售時為 null。 */
    val price: Double? = null,
    val sale: WorkSale = WorkSale.NONE,
    val images: List<String> = emptyList(),
) {
    val details get() = listOfNotNull(category, style, year?.toString()).joinToString("・")

    /** 例如 NT$ 12,800.5。 */
    val formattedPrice
        get() = price?.let { "NT$ " + DecimalFormat("#,##0.##").format(BigDecimal.valueOf(it).setScale(2, RoundingMode.HALF_UP)) }
}
