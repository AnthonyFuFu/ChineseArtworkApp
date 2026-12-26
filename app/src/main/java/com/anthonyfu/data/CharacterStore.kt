package com.anthonyfu.data

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.anthonyfu.model.Glyph
import com.anthonyfu.model.splitHan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** 後端回傳的一個字與它的字形。 */
@Serializable
data class CharacterEntry(val character: String, val fonts: List<Font>) {
    @Serializable
    data class Font(val category: String, val fontName: String, val imageUrl: String)

    val glyphs
        get() = fonts.map { Glyph(character, it.category, it.fontName, ApiClient.imageUrl(it.imageUrl).orEmpty()) }
}

/**
 * 正在查的字與每個字選定的字形。
 * 字典、部首、詩詞與春聯共用，切換時會保留。
 */
class CharacterStore(
    private val scope: CoroutineScope,
    /** 查詢一批字；測試時可替換。 */
    private val fetch: suspend (String) -> List<CharacterEntry> = {
        ApiClient.get("dictionary/characters?q=" + ApiClient.encode(it))
    },
) {
    /** 查過的字；字典沒有收錄的字為空清單。 */
    private var glyphs by mutableStateOf(emptyMap<String, List<Glyph>>())

    /** 每一列選到的字形，第 N 列固定對應集字格的第 N 格。 */
    private var savedSelections by mutableStateOf(emptyList<Glyph?>())
    private var job: Job? = null

    /** 要查的文字，可包含標點；只有漢字會被列出。 */
    var query by mutableStateOf("")
        private set

    /** 勾選的書體，空集合代表全部。 */
    var categories by mutableStateOf(emptySet<String>())
        private set

    var hasFailed by mutableStateOf(false)
        private set

    val characters by derivedStateOf { splitHan(query) }

    /** 目前文字的字形是否都查好了。 */
    val isReady by derivedStateOf { glyphs.keys.containsAll(characters) }

    /** 改變搜尋文字後，只有同位置且同一個字的選擇仍然有效。 */
    val selections by derivedStateOf {
        characters.mapIndexed { index, character ->
            savedSelections.getOrNull(index)?.takeIf { it.character == character }
        }
    }

    /** 依書體篩選後的字形；只影響清單，不影響已填進集字格的字。 */
    fun glyphsOf(character: String) =
        glyphs[character].orEmpty().filter { categories.isEmpty() || it.category in categories }

    fun search(text: String) {
        if (text == query) return
        query = text
        loadGlyphs()
    }

    /** 向後端查詢還沒查過的字；換了文字時取消前一次，失敗後可再次呼叫重試。 */
    fun loadGlyphs() {
        job?.cancel()
        hasFailed = false
        val missing = characters.distinct() - glyphs.keys
        job = scope.launch {
            for (batch in missing.chunked(BATCH_SIZE)) {
                val succeeded = attempt {
                    val found = fetch(batch.joinToString("")).associate { it.character to it.glyphs }
                    glyphs = glyphs + batch.associateWith { found[it].orEmpty() }
                }
                if (!succeeded) {
                    hasFailed = true
                    break
                }
            }
        }
    }

    fun select(index: Int, glyph: Glyph) {
        savedSelections = selections.mapIndexed { position, current -> if (position == index) glyph else current }
    }

    fun toggle(category: String) {
        categories = if (category in categories) categories - category else categories + category
    }

    // 部首頁「要寫的字」

    fun append(character: String) = search(characters.joinToString("") + character)

    fun removeAt(index: Int) = search(characters.filterIndexed { position, _ -> position != index }.joinToString(""))

    fun clear() = search("")

    companion object {
        /** 後端一次最多查詢的字數。 */
        const val BATCH_SIZE = 300
    }
}
