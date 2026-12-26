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
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** 註冊表單；除了地址都是必填。 */
@Serializable
data class Registration(
    val account: String, val password: String, val name: String, val gender: String,
    val phone: String, val email: String,
    /** yyyy-MM-dd。 */
    val birthday: String,
    val address: String,
)

/** 已經註冊、還沒驗證信箱的帳號。 */
data class PendingAccount(val account: String, val password: String, val email: String)

/** Google 確認過、還沒註冊的人；ticket 要在註冊時交回後端。 */
data class GoogleUser(val ticket: String, val email: String, val name: String)

/** 目前開放的註冊方式。 */
@Serializable
data class AccountOptions(val email: Boolean = false, val google: Boolean = false)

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

    /** 等著輸入驗證碼。 */
    var pending by mutableStateOf<PendingAccount?>(null)

    /** 等著填完註冊資料。 */
    var googleUser by mutableStateOf<GoogleUser?>(null)

    /** 正在確認 Google 帳號。 */
    var isCheckingGoogle by mutableStateOf(false)
        private set

    /** 剛從 Google 回來，畫面要切到登入頁；切過去之後設回 false。 */
    var isBackFromGoogle by mutableStateOf(false)

    /** Google 登入沒有成功的原因。 */
    var googleProblem by mutableStateOf<String?>(null)

    /** 還沒問到時為 null。 */
    var options by mutableStateOf<AccountOptions?>(null)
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
        try {
            open(post("login", Credentials(account, password)))
        } catch (e: ApiException) {
            pending = PendingAccount(account, password, e.unverifiedEmail ?: throw e)
        }
    }

    /** 成功後要輸入信箱收到的驗證碼。 */
    suspend fun register(form: Registration): String? = reasonOfFailure {
        post("register", form)
        pending = PendingAccount(form.account, form.password, form.email)
    }

    suspend fun verify(code: String): String? = reasonOfFailure {
        val account = pending ?: return@reasonOfFailure
        open(post("verify", Verification(account.account, account.password, code)))
    }

    suspend fun resendCode(): String? = reasonOfFailure {
        val account = pending ?: return@reasonOfFailure
        post("verify/resend", Credentials(account.account, account.password))
    }

    /** 忘記密碼：把驗證碼寄到註冊時的信箱。 */
    suspend fun forgotPassword(email: String): String? = reasonOfFailure {
        post("password/forgot", mapOf("email" to email))
    }

    /** 驗證碼正確就換成新密碼並登入。 */
    suspend fun resetPassword(email: String, code: String, password: String): String? = reasonOfFailure {
        open(post("password/reset", mapOf("email" to email, "code" to code, "password" to password)))
    }

    suspend fun registerWithGoogle(ticket: String, form: Registration): String? = reasonOfFailure {
        val (account, password, name, gender, phone, _, birthday, address) = form
        open(post("google/register", GoogleRegistration(ticket, verifier(), account, password, name, gender, phone, birthday, address)))
    }

    /** 看看開放哪些註冊方式；連不上時維持原樣。 */
    suspend fun loadOptions() {
        reasonOfFailure { options = ApiClient.get("account/options") }
    }

    /** 要用瀏覽器打開的 Google 登入網址；verifier 留在這台裝置，別的 App 攔到回來的網址也不能用。 */
    fun googleUrl(): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val verifier = encoder.encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })
        storage.edit { putString("verifier", verifier) } // 去瀏覽器時 App 可能被系統收掉
        val challenge = encoder.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        googleProblem = null
        return "${ApiClient.BASE_URL}/api/account/google/start?client=app&challenge=$challenge"
    }

    /** 從 Google 回來：註冊過就登入，否則帶著姓名與信箱去填註冊表單。 */
    fun returnFromGoogle(ticket: String?, error: String?) {
        if (member != null) return
        isBackFromGoogle = true
        googleProblem = when {
            ticket != null -> null
            error == "cancelled" -> "已經取消 Google 登入"
            else -> "Google 登入失敗，請再試一次"
        }
        if (ticket == null) return
        isCheckingGoogle = true
        scope.launch {
            googleProblem = reasonOfFailure {
                val result = post("google", GoogleTicket(ticket, verifier()))
                val user = ApiClient.json.decodeFromString<GoogleResult>(result)
                if (user.token != null) open(result) else googleUser = GoogleUser(ticket, user.email.orEmpty(), user.name.orEmpty())
            }
            isCheckingGoogle = false
        }
    }

    private fun verifier() = storage.getString("verifier", null).orEmpty()

    private suspend inline fun <reified T> post(path: String, body: T) =
        ApiClient.send("POST", "account/$path", null, ApiClient.json.encodeToString(body))

    /** 以後端回傳的 Token 登入。 */
    private fun open(json: String) {
        val session = ApiClient.json.decodeFromString<Session>(json)
        keep(session.token)
        member = session.profile
        pending = null
        googleUser = null
        storage.edit { remove("verifier") }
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
    private class Verification(val account: String, val password: String, val code: String)

    @Serializable
    private class GoogleTicket(val ticket: String, val verifier: String)

    @Serializable
    private class GoogleResult(val token: String? = null, val email: String? = null, val name: String? = null)

    @Serializable
    private class GoogleRegistration(
        val ticket: String, val verifier: String, val account: String, val password: String, val name: String,
        val gender: String, val phone: String, val birthday: String, val address: String,
    )

    @Serializable
    private class Profile(val name: String, val email: String)

    @Serializable
    private class Session(val token: String, val profile: Member)
}
