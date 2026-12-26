package com.anthonyfu.model

import kotlinx.serialization.Serializable

/** 說明頁：關於、聯繫、隱私與條款。文字在 res/raw/site_pages.json，與網站、iOS 使用同一份。 */
@Serializable
data class SitePage(val id: String, val title: String, val lead: String, val sections: List<Section>) {
    @Serializable
    data class Section(val heading: String, val paragraphs: List<String>, val links: List<Link>)

    /** url 為 feedback 時開啟 App 裡的意見回報，其他用瀏覽器開啟。 */
    @Serializable
    data class Link(val label: String, val url: String)
}
