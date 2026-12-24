package com.anthonyfu.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.anthonyfu.model.GridSettings
import com.anthonyfu.model.Member
import com.anthonyfu.ui.theme.Tone

/** 個人資料、色調與集字格預設值，記在這台裝置。 */
class Preferences(context: Context) {
    private val storage = context.getSharedPreferences("preferences", Context.MODE_PRIVATE)

    var member by mutableStateOf(read("member") ?: Member())
        private set

    /** 進入字典時集字格的初始設定。 */
    var gridDefaults by mutableStateOf(read("gridDefaults") ?: GridSettings())
        private set

    var tone by mutableStateOf(read("theme") ?: Tone.LIGHT)
        private set

    fun save(value: Member) {
        member = value
        write("member", value)
    }

    fun save(value: GridSettings) {
        gridDefaults = value
        write("gridDefaults", value)
    }

    fun save(value: Tone) {
        tone = value
        write("theme", value)
    }

    private inline fun <reified T> read(key: String): T? = storage.getString(key, null)?.let {
        runCatching { ApiClient.json.decodeFromString<T>(it) }.getOrNull()
    }

    private inline fun <reified T> write(key: String, value: T) {
        storage.edit { putString(key, ApiClient.json.encodeToString(value)) }
    }
}
