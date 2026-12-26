package com.anthonyfu.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.net.ssl.SSLException

/** 後端回應失敗；reason 是可以給使用者看的原因。unverifiedEmail 是帳號密碼正確、但還沒驗證的信箱。 */
class ApiException(val status: Int, val reason: String?, val unverifiedEmail: String? = null) : IOException("HTTP $status")

/** 後端 ChineseArtwork 的 Web API。 */
object ApiClient {
    const val BASE_URL = "https://chinese-artwork.anthonyfu.duckdns.org"
    private const val TIMEOUT_MS = 15_000
    private const val BOUNDARY = "chinese-artwork-upload-7c1f0a"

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
            if (connection.responseCode !in 200..299) throw ApiException(connection.responseCode, null)
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    /** 帶著登入的 Token 送出請求並回傳 JSON；body 為 JSON 文字或要上傳的圖片。 */
    suspend fun send(method: String, path: String, token: String?, body: Any? = null): String = withContext(Dispatchers.IO) {
        val connection = URL("$BASE_URL/api/$path").openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.useCaches = false
        if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
        try {
            val (type, bytes) = when (body) {
                is String -> "application/json; charset=utf-8" to body.toByteArray()
                is Upload -> "multipart/form-data; boundary=$BOUNDARY" to formData(body)
                else -> null to null
            }
            if (bytes != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", type)
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val status = connection.responseCode
            if (status !in 200..299) {
                val problem = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val detail = runCatching { json.decodeFromString<Problem>(problem) }.getOrNull()
                throw ApiException(status, detail?.message, detail?.email?.takeIf { detail.needsVerification })
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    @Serializable
    private class Problem(val message: String? = null, val needsVerification: Boolean = false, val email: String? = null)

    private fun formData(image: Upload): ByteArray {
        val (name, type) = if (image.isPng) "image.png" to "image/png" else "image.jpg" to "image/jpeg"
        val head = "--$BOUNDARY\r\nContent-Disposition: form-data; name=\"file\"; filename=\"$name\"\r\nContent-Type: $type\r\n\r\n"
        return head.toByteArray() + image.bytes + "\r\n--$BOUNDARY--\r\n".toByteArray()
    }

    /** 後端回傳的圖片路徑（/upload/...，可能含中文與空白）補上網域。 */
    fun imageUrl(path: String?) = path?.let { BASE_URL + encode(it) }

    /** 以 UTF-8 百分號編碼，保留路徑的斜線。 */
    fun encode(text: String) = text.toByteArray().joinToString("") { byte ->
        val char = byte.toInt().toChar()
        if (char in PLAIN) char.toString() else "%%%02X".format(byte)
    }
}

/** 執行後端請求，回傳可以給使用者看的失敗原因，成功時為 null；取消時照常往外丟，不算失敗。 */
suspend fun reasonOfFailure(block: suspend () -> Unit): String? = try {
    block()
    null
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    Log.w("ApiClient", "無法取得資料", e)
    reasonOf(e)
} catch (e: IllegalArgumentException) { // JSON 格式不符
    Log.w("ApiClient", "資料格式不符", e)
    "看不懂伺服器回傳的資料，請更新到最新版的 App。"
}

/** 依連線失敗的種類說明原因，使用者才知道要檢查什麼。 */
fun reasonOf(error: IOException, now: LocalDateTime = LocalDateTime.now()): String = when (error) {
    is ApiException -> error.reason ?: "伺服器發生問題（${error.status}），請稍後再試。"
    is UnknownHostException -> "找不到伺服器。請確認這台裝置已經連上網路，瀏覽器也能打開網頁。"
    // 憑證還沒生效或已過期，多半是裝置的時間不對
    is SSLException ->
        "無法建立安全連線。這台裝置的時間是 ${now.format(DateTimeFormatter.ofPattern("yyyy/M/d H:mm"))}，如果不對，請到系統設定改成自動設定時間。"
    is SocketTimeoutException -> "伺服器太久沒有回應，請確認網路後再試一次。"
    else -> "連不上伺服器，請確認網路後再試一次。"
}
