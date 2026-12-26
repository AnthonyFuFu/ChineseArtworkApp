package com.anthonyfu.model

/** 站內搜尋：以關鍵字找藝術家、作品、春聯與雅稱，規則與網站、iOS App 相同。 */
class SiteSearch(text: String) {
    /** 以空白分隔的關鍵字，每個都要出現。 */
    private val terms = normalize(text).split(Regex("""[\s\u3000]+""")).filter { it.isNotEmpty() }

    val isEmpty get() = terms.isEmpty()

    fun artists(artists: List<Artist>) =
        matches(artists, { it.name }) { listOf(it.era, it.field, it.bio) + it.works }

    fun artworks(artworks: List<Artwork>) =
        matches(artworks, { it.title }) { listOf(it.creator, it.era, it.categoryName, it.medium, it.collection) }

    /** 上下聯、橫批或備註符合的春聯；type 為 null 時不限類別，沒有關鍵字則全部列出。 */
    fun couplets(couplets: List<Couplet>, type: String?) = couplets.filter {
        (type == null || it.type == type) && contains(listOfNotNull(it.upper, it.lower, it.banner, it.note).joinToString(" "))
    }

    /** 雅稱、備註或所指的時間符合的雅稱，沒有符合的組別不列出。 */
    fun aliases(groups: List<AliasGroup>) = groups
        .map { group -> group.copy(names = group.names.filter { contains(listOfNotNull(group.title, it.name, it.note).joinToString(" ")) }) }
        .filter { it.names.isNotEmpty() }

    /** 名稱符合的排在前面。 */
    private fun <T> matches(items: List<T>, name: (T) -> String, details: (T) -> List<String?>): List<T> {
        if (isEmpty) return emptyList()
        val found = items.filter { contains((listOf(name(it)) + details(it).filterNotNull()).joinToString(" ")) }
        return found.sortedByDescending { contains(name(it)) }
    }

    private fun contains(text: String) = normalize(text).let { normalized -> terms.all { it in normalized } }

    /** 忽略大小寫，並視「台」「臺」為同一個字。 */
    private fun normalize(text: String) = text.lowercase().replace('台', '臺')
}
