package com.anthonyfu.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.anthonyfu.R
import com.anthonyfu.model.ArtistPeriod
import com.anthonyfu.model.ArtworkCategory
import com.anthonyfu.model.GridSettings

enum class AppTab(val label: Int, val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_home),
    ARTISTS(R.string.tab_artists, R.drawable.ic_people),
    ARTWORKS(R.string.tab_artworks, R.drawable.ic_image),
    DICTIONARY(R.string.tab_dictionary, R.drawable.ic_book),
    SEARCH(R.string.tab_search, R.drawable.ic_search),
}

/** 字典分頁裡的五個工具。 */
enum class DictionarySection(val label: String) { CHARACTERS("字典"), RADICALS("部首"), POETRY("詩詞"), COUPLETS("春聯"), ALIASES("雅稱") }

/** 目前的分頁，以及各分頁選到的項目；頁尾與捷徑會跨分頁切換。 */
class AppRouter {
    var tab by mutableStateOf(AppTab.HOME)

    /** null 為全部。 */
    var artistPeriod by mutableStateOf<ArtistPeriod?>(null)
    var artworkCategory by mutableStateOf<ArtworkCategory?>(null)
    var section by mutableStateOf(DictionarySection.CHARACTERS)

    /** 詩詞頁選到的朝代與作者；null 時採預設。 */
    var dynastyId by mutableStateOf<Int?>(null)
    var poetId by mutableStateOf<Int?>(null)

    var isGridOpen by mutableStateOf(false)

    /** 集字格與春聯面板上的調整，不會改到帳號設定的預設值；null 代表還沒調整過。 */
    var adjustedGrid by mutableStateOf<GridSettings?>(null)

    /** 字典正在查落款的字，而不是正文；開啟落款時才有作用。 */
    var isSigning by mutableStateOf(false)

    /** 集字格面板正顯示在畫面上。 */
    val isGridShowing get() = isGridOpen && tab == AppTab.DICTIONARY && section == DictionarySection.CHARACTERS

    fun showArtists(period: ArtistPeriod? = null) {
        artistPeriod = period
        tab = AppTab.ARTISTS
    }

    fun showArtworks(category: ArtworkCategory? = null) {
        artworkCategory = category
        tab = AppTab.ARTWORKS
    }

    /** 帶著新的文字到字典；帶來的是正文，落款由呼叫端再指定。 */
    fun showDictionary(section: DictionarySection = DictionarySection.CHARACTERS) {
        isSigning = false
        this.section = section
        tab = AppTab.DICTIONARY
    }
}
