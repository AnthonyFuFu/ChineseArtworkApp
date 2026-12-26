package com.anthonyfu

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.anthonyfu.ui.components.Gutter
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** 版面檢查：每一頁的標題都從同一條左緣開始，集字格展開後看得到整張紙。 */
class LayoutTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    /** 狀態由 App 持有，前一個測試可能讓集字格開著或換了紙張。 */
    @Before
    fun resetGrid() = rule.runOnUiThread {
        val router = (rule.activity.application as App).state.router
        router.isGridOpen = false
        router.adjustedGrid = null
    }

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
        rule.onNodeWithText("春聯").performClick()
        assertTitleStartsAtGutter("春聯選字")
        rule.onNodeWithText("雅稱").performClick()
        assertTitleStartsAtGutter("月份雅稱")
    }

    private fun openCharacters() {
        openTab("字典")
        rule.onAllNodesWithText("字典").onFirst().performClick()
    }

    private fun assertInside(node: SemanticsNodeInteraction) {
        val screen = rule.onAllNodes(isRoot()).onFirst().getBoundsInRoot()
        val box = node.getBoundsInRoot()
        assertTrue("$box 超出 $screen", box.left >= 0.dp && box.top >= 0.dp && box.right <= screen.right && box.bottom <= screen.bottom)
    }

    @Test
    fun paperStaysVisibleWithOptionsOpen() {
        openCharacters()
        rule.onNodeWithContentDescription("展開集字格").performClick()
        for (paper in listOf("春聯", "集字格")) {
            rule.onAllNodesWithText(paper).onLast().performClick() // 上方切換列也有「春聯」；切換紙張時會展開設定
            val canvas = rule.onNode(hasContentDescription("$paper，已填", substring = true))
            canvas.assertHeightIsAtLeast(100.dp)
            assertInside(canvas)
        }
        rule.onNodeWithContentDescription("收合").performClick()
        rule.onNodeWithContentDescription("展開集字格").assertExists()
    }

    /** 收合時和客服按鈕並排，兩者都不蓋住對方。 */
    @Test
    fun collapsedBarLeavesRoomForChat() {
        openCharacters()
        val bar = rule.onNodeWithContentDescription("展開集字格")
        assertInside(bar)
        assertTrue(bar.getBoundsInRoot().right <= rule.onNodeWithContentDescription("開啟客服對話").getBoundsInRoot().left)
    }
}
