package com.anthonyfu.data

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.anthonyfu.model.AliasGroup
import com.anthonyfu.model.Article
import com.anthonyfu.model.Artist
import com.anthonyfu.model.Artwork
import com.anthonyfu.model.Banner
import com.anthonyfu.model.Couplet
import com.anthonyfu.model.Dynasty
import com.anthonyfu.model.Radical
import com.anthonyfu.model.ResidentArtist
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** 一份後端清單與它的載入狀態；只載入一次，失敗可重試。 */
class Remote<T>(private val scope: CoroutineScope, private val fetch: suspend () -> List<T>) {
    private var value by mutableStateOf<List<T>?>(null)
    private var job: Job? = null

    /** 載入失敗的原因。 */
    var failure by mutableStateOf<String?>(null)
        private set

    /** 已載入的資料；尚未載入時為空清單。 */
    val items get() = value.orEmpty()
    val isReady get() = value != null

    /** 尚未載入時才會連線；不隨畫面消失而取消，切換分頁不會中斷。 */
    fun load() {
        if (isReady || job?.isActive == true) return
        failure = null
        job = scope.launch { failure = reasonOfFailure { value = fetch() } }
    }
}

/** 從後端載入的內容，各頁共用。 */
class ContentStore(scope: CoroutineScope) {
    val articles = Remote<Article>(scope) { ApiClient.get("news") }
    val banners = Remote<Banner>(scope) { ApiClient.get("news/banners") }
    val artists = Remote<Artist>(scope) { ApiClient.get("famousArtist") }

    /** 可以傳訊息、購買作品的藝術家。 */
    val residents = Remote<ResidentArtist>(scope) { ApiClient.get("resident-artist") }
    val artworks = Remote<Artwork>(scope) { ApiClient.get("famousArtwork") }
    val dynasties = Remote<Dynasty>(scope) { ApiClient.get("poetry") }

    /** 春聯、橫批與四字吉語。 */
    val couplets = Remote<Couplet>(scope) { ApiClient.get("couplet") }

    /** 月份、季節、節氣與每一天的雅稱，已依時間排好。 */
    val aliases = Remote<AliasGroup>(scope) { ApiClient.get("month-alias") }

    /** 字典收錄的書體。 */
    val scriptStyles = Remote<String>(scope) { ApiClient.get("dictionary/styles") }
    val radicals = Remote<Radical>(scope) { ApiClient.get("dictionary/radicals") }

    /** 有作品的分類，順序依作品出現的先後。 */
    val artworkCategories by derivedStateOf { artworks.items.map { it.category }.distinct() }
}
