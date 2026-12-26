package com.anthonyfu.data

import com.anthonyfu.model.GridSettings
import com.anthonyfu.model.GuideStyle
import com.anthonyfu.model.Member
import com.anthonyfu.model.Seals
import com.anthonyfu.model.splitHan
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterStoreTest {
    private val requests = mutableListOf<String>()

    /** 有值時，查詢會等它完成才繼續。 */
    private var gate: CompletableDeferred<Unit>? = null

    private val store = CharacterStore(CoroutineScope(Dispatchers.Unconfined)) { characters ->
        requests += characters
        gate?.await()
        // 每個字回傳小篆與金文各一種；「缺」沒有收錄
        splitHan(characters).filter { it != "缺" }.map { character ->
            CharacterEntry(character, listOf("小篆", "金文").map { CharacterEntry.Font(it, "$it 1", "/upload/$character.png") })
        }
    }

    @Test
    fun loadsEachCharacterOnce() {
        store.search("永，永缺")
        assertEquals(listOf("永缺"), requests)
        assertTrue(store.isReady)
        assertEquals(2, store.glyphsOf("永").size)
        assertTrue(store.glyphsOf("缺").isEmpty())
        store.search("永字")
        assertEquals("字", requests[1])
    }

    @Test
    fun splitsLongTextIntoBatches() {
        store.search((0..CharacterStore.BATCH_SIZE).joinToString("") { (0x4e00 + it).toChar().toString() })
        assertEquals(listOf(300, 1), requests.map { it.length })
        assertTrue(store.isReady)
    }

    @Test
    fun keepsSelectionOnlyForSamePositionAndCharacter() {
        store.search("永永")
        val glyph = store.glyphsOf("永").first()
        store.select(1, glyph)
        assertEquals(listOf(null, glyph), store.selections)
        store.search("字永")
        assertEquals(listOf(null, glyph), store.selections)
        store.search("永字")
        assertNull(store.selections[0])
        assertNull(store.selections[1])
    }

    @Test
    fun filtersByCategory() {
        store.search("永")
        store.toggle("金文")
        assertEquals(1, store.glyphsOf("永").size)
        store.toggle("金文")
        assertEquals(2, store.glyphsOf("永").size)
    }

    @Test
    fun retriesAfterFailureAndIgnoresStaleOnes() {
        val stale = CompletableDeferred<Unit>().also { gate = it }
        store.search("永")
        val current = CompletableDeferred<Unit>().also { gate = it }
        store.search("字")
        stale.completeExceptionally(IllegalArgumentException())
        assertFalse(store.hasFailed)
        current.completeExceptionally(IllegalArgumentException())
        assertTrue(store.hasFailed)
        gate = null
        store.loadGlyphs()
        assertFalse(store.hasFailed)
        assertTrue(store.isReady)
    }

    @Test
    fun editsPickedCharacters() {
        store.search("天，地")
        store.append("玄")
        assertEquals("天地玄", store.query)
        store.removeAt(1)
        assertEquals("天玄", store.query)
        store.clear()
        assertTrue(store.characters.isEmpty())
    }

    @Test
    fun encodesImagePaths() {
        assertEquals("/upload/%E6%B0%B8_1%20a.png", ApiClient.encode("/upload/永_1 a.png"))
        assertEquals("%F0%A0%AE%B7%3F%26", ApiClient.encode("𠮷?&"))
    }

    /** 之前 Java 版存在手機上的設定要能沿用。 */
    @Test
    fun readsSettingsSavedByPreviousVersion() {
        val grid = """{"columns":5,"rows":9,"emptyRows":2,"guide":"NINE","ratio":"TALL"}"""
        assertEquals(GuideStyle.NINE, ApiClient.json.decodeFromString<GridSettings>(grid).guide)
        val member = """{"kind":"member","account":"w","name":"王","email":"a@b","canRename":true,"avatarUrl":null,"seals":{"opening":"/a.png","corner":null}}"""
        assertEquals(Member("member", "w", "王", "a@b", true, null, Seals(opening = "/a.png")), ApiClient.json.decodeFromString<Member>(member))
    }
}
