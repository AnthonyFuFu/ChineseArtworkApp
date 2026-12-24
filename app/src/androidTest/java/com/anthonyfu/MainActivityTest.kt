package com.anthonyfu

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Rule
import org.junit.Test

/** 在模擬器或手機上操作畫面；資料來自正式後端，需要網路。 */
@OptIn(ExperimentalTestApi::class)
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    /** 等後端資料載入後出現。 */
    private fun waitForText(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), 15_000)

    private fun type(hint: Int, text: String) =
        rule.onNode(hasSetTextAction() and hasContentDescription(rule.activity.getString(hint))).performTextReplacement(text)

    /** 字典頁裡也有同名的切換鈕，分頁列在最後。 */
    private fun openDictionary() = rule.onAllNodesWithText("字典").onLast().performClick()

    @Test
    fun looksUpRadicalOfCharacter() {
        openDictionary()
        rule.onNodeWithText("部首").performClick()
        waitForText("水部")
        type(R.string.lookup_hint, "林")
        waitForText("木部")
        type(R.string.lookup_hint, "㐂")
        waitForText(rule.activity.getString(R.string.lookup_missed))
    }

    @Test
    fun searchesArtists() {
        rule.onNodeWithText("搜尋").performClick()
        type(R.string.search_hint, "王羲之")
        waitForText("後世尊為「書聖」，行書飄逸流暢，影響歷代書家至深。")
        type(R.string.search_hint, "查無此人")
        waitForText(rule.activity.getString(R.string.nothing_found))
    }

    @Test
    fun fillsGridWithSelectedGlyph() {
        openDictionary()
        rule.onAllNodesWithText("字典").onFirst().performClick()
        type(R.string.query_hint, "永")
        rule.onNodeWithText("查字").performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription("永 甲骨 1"), 15_000)
        rule.onNodeWithContentDescription("永 甲骨 1").performClick()
        waitForText("1 / 1 字已選")
        rule.onNodeWithContentDescription("展開集字格").performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription("集字格，已填 1 個字"), 5_000)
    }
}
