package com.anthonyfu

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollToNode

/** 頁面是直向清單；同一頁還有橫向的選項列與輪播，要排除。 */
private val isPageList = hasScrollToNodeAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

/** 捲到指定的內容，小螢幕上才看得到。 */
fun ComposeTestRule.scrollPageTo(target: SemanticsMatcher) {
    onAllNodes(isPageList).onFirst().performScrollToNode(target)
}
