package com.anthonyfu.data

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.anthonyfu.model.ChatMessage
import com.anthonyfu.model.ChatRoom
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/** 會員與駐站藝術家的對話清單與未讀數。 */
class ChatStore(private val account: AccountStore) {
    private var owner: String? = null

    /** 自己的對話，最近的在前；還沒載入時為 null。 */
    var rooms by mutableStateOf<List<ChatRoom>?>(null)
        private set

    /** 對話清單載入失敗的原因。 */
    var failure by mutableStateOf<String?>(null)
        private set

    val unread by derivedStateOf { rooms.orEmpty().sumOf { it.unread } }

    /** 登入期間定時更新，直到取消；accountId 為 null 代表沒有登入。 */
    suspend fun watch(accountId: String?) {
        if (owner != accountId) { // 換了帳號，不能留著前一個人的對話
            owner = accountId
            rooms = null
            failure = null
        }
        while (accountId != null) {
            refresh()
            delay(ROOMS_INTERVAL_MS)
        }
    }

    suspend fun refresh() {
        val id = owner ?: return
        failure = reasonOfFailure {
            val loaded = ApiClient.json.decodeFromString<List<ChatRoom>>(account.request("GET", "chat/rooms"))
            if (owner == id) rooms = loaded
        }
    }

    /** 取得訊息，同時標示為已讀。 */
    suspend fun messages(roomId: Int, after: Int?, before: Int?): List<ChatMessage> {
        val query = if (after != null) "?after=$after" else if (before != null) "?before=$before" else ""
        val messages = ApiClient.json.decodeFromString<List<ChatMessage>>(account.request("GET", "chat/rooms/$roomId/messages$query"))
        if (rooms.orEmpty().any { it.id == roomId && it.unread > 0 }) {
            rooms = rooms?.map { if (it.id == roomId) it.copy(unread = 0) else it }
        }
        return messages
    }

    suspend fun reply(roomId: Int, text: String): Sent = post("chat/rooms/$roomId/messages", Outgoing(text))

    /** 傳訊息給駐站藝術家；第一次會建立對話。 */
    suspend fun contact(artistId: Int, text: String, artworkId: Int?): Sent =
        post("chat/artists/$artistId/messages", Outgoing(text, artworkId))

    private suspend fun post(path: String, body: Outgoing): Sent =
        ApiClient.json.decodeFromString(account.request("POST", path, ApiClient.json.encodeToString(body)))

    @Serializable
    private class Outgoing(val text: String, val artworkId: Int? = null)

    @Serializable
    class Sent(val roomId: Int, val message: ChatMessage)

    private companion object {
        const val ROOMS_INTERVAL_MS = 20_000L
    }
}

/** 正在看的對話；fetch 依 after（只要更新的）或 before（只要更早的）取得訊息。 */
class Conversation(private val fetch: suspend (after: Int?, before: Int?) -> List<ChatMessage>) {
    /** 由舊到新；還沒載入時為 null。 */
    var messages by mutableStateOf<List<ChatMessage>?>(null)
        private set
    var hasEarlier by mutableStateOf(false)
        private set
    var failure by mutableStateOf<String?>(null)
        private set

    suspend fun update() {
        val last = messages?.lastOrNull()?.id
        val isFirst = messages == null
        val problem = reasonOfFailure {
            val loaded = fetch(last, null)
            if (isFirst) hasEarlier = loaded.size == PAGE_SIZE
            add(loaded)
        }
        failure = problem.takeIf { messages == null } // 已經有內容時，下次再試就好
    }

    suspend fun loadEarlier() {
        val first = messages?.firstOrNull()?.id ?: return
        hasEarlier = false
        val problem = reasonOfFailure {
            val loaded = fetch(null, first)
            add(loaded)
            hasEarlier = loaded.size == PAGE_SIZE
        }
        if (problem != null) hasEarlier = true
    }

    /** 定時更新和送出可能拿到同一則，以編號去除重複。 */
    fun add(added: List<ChatMessage>) {
        messages = (messages.orEmpty() + added).distinctBy { it.id }.sortedBy { it.id }
    }

    companion object {
        /** 後端一次最多回傳的訊息數。 */
        const val PAGE_SIZE = 100
        const val INTERVAL_MS = 4000L
    }
}
