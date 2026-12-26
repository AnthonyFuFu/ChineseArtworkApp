package com.anthonyfu.data

import com.anthonyfu.model.ChatMessage
import com.anthonyfu.model.ResidentWork
import com.anthonyfu.model.formatChatTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.net.ssl.SSLHandshakeException

class ConversationTest {
    private fun message(id: Int) = ChatMessage(id, "第 $id 則", 0, isMine = false)

    /** 伺服器上的訊息。 */
    private var stored = (1..150).map(::message)
    private var isOffline = false
    private val conversation = Conversation { after, before ->
        if (isOffline) throw UnknownHostException()
        if (after != null) stored.filter { it.id > after }.take(Conversation.PAGE_SIZE)
        else stored.filter { before == null || it.id < before }.takeLast(Conversation.PAGE_SIZE)
    }

    @Test
    fun loadsNewestThenEarlierMessages() = runBlocking {
        conversation.update()
        assertEquals((51..150).toList(), conversation.messages?.map { it.id })
        assertTrue(conversation.hasEarlier)
        conversation.loadEarlier()
        assertEquals((1..150).toList(), conversation.messages?.map { it.id })
        assertFalse(conversation.hasEarlier)
    }

    @Test
    fun keepsOneCopyOfSentMessage() = runBlocking {
        conversation.update()
        stored = stored + message(151) + message(152)
        conversation.add(listOf(message(152)))
        conversation.update()
        assertEquals(1, conversation.messages?.count { it.id == 152 })
    }

    @Test
    fun showsFailureOnlyBeforeAnythingIsLoaded() = runBlocking {
        isOffline = true
        conversation.update()
        assertNotNull(conversation.failure)
        isOffline = false
        conversation.update()
        assertNull(conversation.failure)
        isOffline = true
        conversation.update()
        conversation.loadEarlier()
        assertNull(conversation.failure)
        assertTrue(conversation.hasEarlier)
    }

    @Test
    fun explainsWhyConnectionFailed() {
        assertTrue("找不到伺服器" in reasonOf(UnknownHostException()))
        assertTrue("2024/3/5 8:07" in reasonOf(SSLHandshakeException(""), LocalDateTime.of(2024, 3, 5, 8, 7)))
        assertTrue("502" in reasonOf(ApiException(502, null)))
        assertEquals("帳號或密碼錯誤", reasonOf(ApiException(400, "帳號或密碼錯誤")))
        assertTrue("連不上伺服器" in reasonOf(IOException()))
    }

    @Test
    fun formatsTimeAndPrice() {
        val time = LocalDateTime.of(2026, 12, 27, 9, 5).toInstant(ZoneOffset.UTC).toEpochMilli()
        fun shown(today: LocalDate) = formatChatTime(time, today, ZoneOffset.UTC)
        assertEquals("9:05", shown(LocalDate.of(2026, 12, 27)))
        assertEquals("12/27 9:05", shown(LocalDate.of(2026, 12, 28)))
        assertEquals("2026/12/27 9:05", shown(LocalDate.of(2027, 1, 1)))
        assertEquals("NT$ 12,800.5", ResidentWork(1, "", "", "", "", price = 12800.50).formattedPrice)
        assertEquals("NT$ 15,000", ResidentWork(1, "", "", "", "", price = 15000.0).formattedPrice)
    }
}
