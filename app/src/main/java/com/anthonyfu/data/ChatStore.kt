package com.anthonyfu.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ChatMessage(val text: String, val fromUser: Boolean)

/** 客服對話；目前為模擬回覆，之後改接後端。 */
class ChatStore(private val scope: CoroutineScope) {
    var messages by mutableStateOf(listOf(ChatMessage("您好！有什麼我可以幫助您的嗎？", fromUser = false)))
        private set

    fun send(text: String) {
        if (text.isBlank()) return
        messages += ChatMessage(text, fromUser = true)
        scope.launch {
            delay(REPLY_DELAY_MS)
            messages += ChatMessage("您剛才說: \"$text\"，我會盡快回覆您。", fromUser = false)
        }
    }

    companion object {
        const val AGENT_NAME = "小助手"
        private const val REPLY_DELAY_MS = 1000L
    }
}
