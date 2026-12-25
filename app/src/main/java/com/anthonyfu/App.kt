package com.anthonyfu

import android.app.Application
import com.anthonyfu.data.ApiClient
import com.anthonyfu.data.AppRouter
import com.anthonyfu.data.CharacterStore
import com.anthonyfu.data.ChatStore
import com.anthonyfu.data.ContentStore
import com.anthonyfu.data.Preferences
import com.anthonyfu.model.SitePage
import kotlinx.coroutines.MainScope

/** 各畫面共用的狀態。 */
class AppState(app: Application) {
    private val scope = MainScope()

    val content = ContentStore(scope)
    val characters = CharacterStore(scope)
    val preferences = Preferences(app)
    val chat = ChatStore(scope)
    val router = AppRouter()
    val sitePages: List<SitePage> =
        app.resources.openRawResource(R.raw.site_pages).bufferedReader().use { ApiClient.json.decodeFromString(it.readText()) }
}

class App : Application() {
    val state by lazy { AppState(this) }
}
