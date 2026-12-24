package com.anthonyfu.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 後端 ChineseArtwork 的 Web API。 */
object ApiClient {
    private const val BASE_URL = "https://chinese-artwork.anthonyfu.duckdns.org"
    private const val TIMEOUT_MS = 15_000

    /** 網址路徑中不需要編碼的字元。 */
    private const val PLAIN = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~/"

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /** 以 GET 取得 JSON；連不上、狀態碼不是 2xx 或格式不符時丟出例外。 */
    suspend inline fun <reified T> get(path: String): T {
        val text = read(path)
        return withContext(Dispatchers.Default) { json.decodeFromString(text) }
    }

    suspend fun read(path: String): String = withContext(Dispatchers.IO) {
        val connection = URL("$BASE_URL/api/$path").openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        try {
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /** 後端回傳的圖片路徑（/upload/...，可能含中文與空白）補上網域。 */
    fun imageUrl(path: String?) = path?.let { BASE_URL + encode(it) }

    /** 以 UTF-8 百分號編碼，保留路徑的斜線。 */
    fun encode(text: String) = text.toByteArray().joinToString("") { byte ->
        val char = byte.toInt().toChar()
        if (char in PLAIN) char.toString() else "%%%02X".format(byte)
    }
}

/** 執行一次後端請求並回傳是否成功；取消時照常往外丟，不算失敗。 */
suspend fun attempt(block: suspend () -> Unit): Boolean = try {
    block()
    true
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    Log.w("ApiClient", "無法取得資料", e)
    false
} catch (e: IllegalArgumentException) { // JSON 格式不符
    Log.w("ApiClient", "資料格式不符", e)
    false
}
