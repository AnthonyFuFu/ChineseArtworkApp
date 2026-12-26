package com.anthonyfu.model

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 會員與駐站藝術家的一段對話；name 與 avatarUrl 是對方的。 */
@Serializable
data class ChatRoom(
    val id: Int,
    val artistId: Int,
    val name: String,
    val avatarUrl: String? = null,
    val lastText: String,
    /** 毫秒時間戳，lastTime 與訊息的 time 相同。 */
    val lastTime: Long,
    val unread: Int,
)

@Serializable
data class ChatMessage(
    val id: Int,
    val text: String,
    val time: Long,
    val isMine: Boolean,
    /** 詢問的作品名稱。 */
    val artwork: String? = null,
)

/** 今天的訊息只顯示時間，其他加上日期。 */
fun formatChatTime(time: Long, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): String {
    val date = Instant.ofEpochMilli(time).atZone(zone)
    val clock = "%d:%02d".format(date.hour, date.minute)
    val day = "${date.monthValue}/${date.dayOfMonth}"
    return when {
        date.toLocalDate() == today -> clock
        date.year == today.year -> "$day $clock"
        else -> "${date.year}/$day $clock"
    }
}
