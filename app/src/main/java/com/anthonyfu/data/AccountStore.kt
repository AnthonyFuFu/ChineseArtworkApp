package com.anthonyfu.data

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.anthonyfu.model.Member
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.IOException

/** 要上傳的圖片。 */
class Upload(val bytes: ByteArray, val isPng: Boolean)

/** 登入中的帳號（會員或藝術家）。資料存在後端，這台裝置只記住登入的 Token。 */
class AccountStore(context: Context, private val scope: CoroutineScope) {
    /** 不列入系統備份，見 res/xml/backup_rules.xml。 */
    private val storage = context.getSharedPreferences("session", Context.MODE_PRIVATE)
    private var token = storage.getString("token", null)

    /** 沒有登入時為 null。 */
    var member by mutableStateOf<Member?>(null)
        private set

    /** 還在確認上次的登入是否有效。 */
    var isRestoring by mutableStateOf(token != null)
        private set

    init {
        // 登入功能推出前的示範資料
        context.getSharedPreferences("preferences", Context.MODE_PRIVATE).edit { remove("member") }
        restore()
    }

    /** 確認上次的登入；連不上時保留 Token，下次再試。 */
    fun restore() {
        if (token == null || member != null) return
        isRestoring = true
        scope.launch {
            send("GET", "account")
            isRestoring = false
        }
    }

    // 以下都回傳失敗的原因，成功時為 null

    suspend fun logIn(account: String, password: String): String? = reasonOfFailure {
        val body = ApiClient.json.encodeToString(Credentials(account, password))
        val session = ApiClient.json.decodeFromString<Session>(ApiClient.send("POST", "account/login", null, body))
        keep(session.token)
        member = session.profile
    }

    suspend fun save(name: String, email: String) = send("PUT", "account", ApiClient.json.encodeToString(Profile(name, email)))

    suspend fun upload(slot: String, image: Upload) = send("PUT", "account/images/$slot", image)

    suspend fun removeImage(slot: String) = send("DELETE", "account/images/$slot")

    fun logOut() {
        keep(null)
        member = null
    }

    private suspend fun send(method: String, path: String, body: Any? = null): String? {
        val sent = token
        return reasonOfFailure {
            try {
                val profile = ApiClient.json.decodeFromString<Member>(ApiClient.send(method, path, sent, body))
                if (token == sent) member = profile // 等待期間可能已經登出
            } catch (e: ApiException) {
                if (e.status == 401 && token == sent) logOut() // 過期，或在別處換過密碼
                throw e
            }
        }
    }

    private suspend fun reasonOfFailure(block: suspend () -> Unit): String? = try {
        block()
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        e.reason ?: "發生問題，請稍後再試"
    } catch (e: IOException) {
        Log.w("AccountStore", "連不上伺服器", e)
        "連不上伺服器，請稍後再試"
    } catch (e: IllegalArgumentException) { // JSON 格式不符
        Log.w("AccountStore", "資料格式不符", e)
        "發生問題，請稍後再試"
    }

    private fun keep(value: String?) {
        token = value
        storage.edit { putString("token", value) }
    }

    @Serializable
    private class Credentials(val account: String, val password: String)

    @Serializable
    private class Profile(val name: String, val email: String)

    @Serializable
    private class Session(val token: String, val profile: Member)
}
