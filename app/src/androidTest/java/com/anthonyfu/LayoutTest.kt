package com.anthonyfu

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.anthonyfu.ui.components.Gutter
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** 版面檢查：每一頁的標題都從同一條左緣開始，集字格展開後看得到格子。 */
class LayoutTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    /** 狀態由 App 持有，前一個測試可能讓集字格開著。 */
    @Before
    fun closeGrid() = rule.runOnUiThread { (rule.activity.application as App).state.router.isGridOpen = false }

    private fun openTab(name: String) = rule.onAllNodesWithText(name).onLast().performClick()

    private fun assertTitleStartsAtGutter(title: String) {
        val heading = hasText(title) and isHeading()
        rule.scrollPageTo(heading)
        rule.onNode(heading).assertLeftPositionInRootIsEqualTo(Gutter)
    }

    @Test
    fun titlesShareTheSameLeftEdge() {
        openTab("首頁")
        assertTitleStartsAtGutter("最新消息")
        openTab("藝術家")
        assertTitleStartsAtGutter("藝術家")
        openTab("藝術品")
        assertTitleStartsAtGutter("作品")
        openTab("字典")
        rule.onAllNodesWithText("字典").onFirst().performClick()
        assertTitleStartsAtGutter("書法字典")
        rule.onNodeWithText("部首").performClick()
        assertTitleStartsAtGutter("部首檢字")
        rule.onNodeWithText("詩詞").performClick()
        assertTitleStartsAtGutter("詩詞選字")
    }

    @Test
    fun gridStaysVisibleWhenPanelOpens() {
        openTab("字典")
        rule.onAllNodesWithText("字典").onFirst().performClick()
        rule.onNodeWithContentDescription("展開集字格").performClick()
        rule.waitForIdle()
        rule.onNode(hasContentDescription("集字格，已填", substring = true)).assertHeightIsAtLeast(100.dp)
    }
}
