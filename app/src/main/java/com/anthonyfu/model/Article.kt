package com.anthonyfu.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ArticleType(val label: String) {
    @SerialName("event") EVENT("活動"),
    @SerialName("news") NEWS("消息"),
    @SerialName("exhibition") EXHIBITION("展覽"),
    @SerialName("update") UPDATE("更新"),
}

/** 有詳細頁的文章（最新消息、精選專題）。 */
@Serializable
data class Article(
    val id: Int,
    val title: String,
    @SerialName("content") val summary: String,
    val type: ArticleType,
    /** ISO 日期，例如 2023-12-15。 */
    val date: String,
    val imageUrl: String? = null,
    val linkText: String? = null,
    /** 內文段落。 */
    val body: List<String> = emptyList(),
) {
    /** 顯示用日期，例如 2023年12月15日。 */
    val formattedDate: String
        get() {
            val (year, month, day) = date.split("-").mapNotNull { it.toIntOrNull() }.takeIf { it.size == 3 } ?: return date
            return "${year}年${month}月${day}日"
        }
}

/** 首頁輪播；按鈕連往對應的最新消息。 */
@Serializable
data class Banner(
    val id: Int,
    val newsId: Int,
    val title: String,
    val subtitle: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val buttonText: String? = null,
)
