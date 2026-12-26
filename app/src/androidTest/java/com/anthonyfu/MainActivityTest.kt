package com.anthonyfu

import androidx.compose.ui.semantics.SemanticsActions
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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.anthonyfu.data.GoogleUser
import com.anthonyfu.data.PendingAccount
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** 在模擬器或手機上操作畫面；資料來自正式後端，需要網路。 */
@OptIn(ExperimentalTestApi::class)
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val state get() = (rule.activity.application as App).state

    /** 狀態由 App 持有，前一個測試可能讓集字格開著或換了紙張。 */
    @Before
    fun resetGrid() = rule.runOnUiThread {
        state.router.isGridOpen = false
        state.router.adjustedGrid = null
        state.router.isSigning = false
    }

    /** 等後端資料載入後出現。 */
    private fun waitForText(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), 15_000)

    /** 小螢幕或字級很大時，內容在畫面下方，往上滑才會出現。 */
    private fun swipeToText(text: String) {
        rule.waitUntil(15_000) { state.content.radicals.isReady }
        repeat(5) {
            if (rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isEmpty()) {
                rule.onAllNodes(isPageList).onFirst().performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.4f) }
            }
        }
        waitForText(text)
    }

    private fun type(hint: Int, text: String) =
        rule.onNode(hasSetTextAction() and hasContentDescription(rule.activity.getString(hint))).performTextReplacement(text)

    /** 字典頁裡也有同名的切換鈕，分頁列在最後。 */
    private fun openDictionary() = rule.onAllNodesWithText("字典").onLast().performClick()

    @Test
    fun looksUpRadicalOfCharacter() {
        openDictionary()
        rule.onNodeWithText("部首").performClick()
        swipeToText("水部")
        type(R.string.lookup_hint, "林")
        swipeToText("木部")
        type(R.string.lookup_hint, "㐂")
        waitForText(rule.activity.getString(R.string.lookup_missed))
    }

    @Test
    fun opensEverySitePageFromFooter() {
        rule.onNodeWithText("首頁").performClick()
        for (page in state.sitePages) {
            rule.scrollPageTo(hasText("關於我們"))
            rule.onNodeWithText(page.title).performSemanticsAction(SemanticsActions.OnClick)
            waitForText(page.lead)
            rule.onNodeWithContentDescription("返回").performClick()
            waitForText("首頁")
        }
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
    fun bringsCoupletToMatchingPaper() {
        openDictionary()
        rule.onNodeWithText("春聯").performClick()
        rule.waitUntil(15_000) { state.content.couplets.isReady }
        type(R.string.couplet_search_hint, "天增歲月")
        rule.scrollPageTo(hasText("天增歲月人增壽", substring = true))
        rule.onNodeWithText("天增歲月人增壽", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntil(15_000) { state.characters.isReady }
        rule.scrollPageTo(hasText("上聯 第 1 字"))
        rule.onNodeWithContentDescription("展開春聯").performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription("春聯，已填 0 個字"), 5_000)
    }

    @Test
    fun bringsAliasToDictionary() {
        openDictionary()
        rule.onNodeWithText("雅稱").performClick()
        rule.waitUntil(15_000) { state.content.aliases.isReady }
        type(R.string.alias_search_hint, "桂月")
        rule.scrollPageTo(hasText("八月"))
        rule.onAllNodesWithText("桂月").onLast().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitUntil(15_000) { state.characters.isReady }
        rule.scrollPageTo(hasText("0 / 2 字已選"))
    }

    @Test
    fun writesSignatureInBlankRows() {
        openDictionary()
        rule.onAllNodesWithText("字典").onFirst().performClick()
        rule.runOnUiThread {
            state.characters.search("永")
            state.signature.clear()
        }
        rule.onNodeWithContentDescription("展開集字格").performClick()
        if (rule.onAllNodesWithText("落款行數").fetchSemanticsNodes().isEmpty()) rule.onNodeWithText("設定").performClick()
        rule.onNodeWithText("落款").performScrollTo().performClick()
        rule.onNodeWithText("二行").performScrollTo().performClick()
        rule.onNodeWithText("輸入落款的字", substring = true).performScrollTo().performClick()
        type(R.string.signature_first_line, "桂")
        type(R.string.signature_second_line, "月")
        rule.onNodeWithText("查字").performClick()
        rule.waitUntil(15_000) { state.signature.isReady }
        rule.scrollPageTo(hasText("落款 第 1 行 第 1 字"))
        rule.scrollPageTo(hasText("落款 第 2 行 第 1 字"))
        rule.scrollPageTo(hasContentDescription("月 甲骨 1"))
        rule.runOnUiThread { state.signature.select(0, state.signature.glyphsOf("桂").first()) }
        rule.scrollPageTo(hasText("1 / 2 字已選"))
        if (!state.router.isGridOpen) rule.onNodeWithContentDescription("展開集字格").performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription("集字格，已填 1 個字"), 5_000)
        // 正文還在
        rule.runOnUiThread { state.router.isGridOpen = false }
        rule.onNodeWithText("正文").performClick()
        rule.scrollPageTo(hasText("第 1 格"))
    }

    @Test
    fun fillsGridWithSelectedGlyph() {
        openDictionary()
        rule.onAllNodesWithText("字典").onFirst().performClick()
        type(R.string.query_hint, "永")
        rule.onNodeWithText("查字").performClick()
        rule.waitUntil(15_000) { state.characters.isReady }
        rule.scrollPageTo(hasText("第 1 格"))
        // 小螢幕上字形可能只露出一角，直接觸發點按
        rule.onNodeWithContentDescription("永 甲骨 1").performSemanticsAction(SemanticsActions.OnClick)
        rule.scrollPageTo(hasText("1 / 1 字已選"))
        rule.onNodeWithContentDescription("展開集字格").performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription("集字格，已填 1 個字"), 5_000)
    }

    /** 集字格的「登入後蓋上我的印章」會帶到登入頁，沒填帳密時留在原地提示。 */
    @Test
    fun guidesGuestFromGridToLogin() {
        rule.runOnUiThread { state.account.logOut() }
        openDictionary()
        rule.onAllNodesWithText("字典").onFirst().performClick()
        rule.runOnUiThread { state.characters.search("永") }
        rule.onNodeWithContentDescription("展開集字格").performClick()
        if (rule.onAllNodesWithText("空白行").fetchSemanticsNodes().isEmpty()) rule.onNodeWithText("設定").performClick()
        rule.onNodeWithText(rule.activity.getString(R.string.log_in_for_seals), substring = true).performScrollTo().performClick()
        waitForText(rule.activity.getString(R.string.log_in_description))
        rule.onAllNodesWithText("登入").onLast().performScrollTo().performClick()
        waitForText(rule.activity.getString(R.string.credentials_required))
    }

    /** 用 Google 註冊時姓名與信箱已經帶好；沒填完時指出缺哪些，不會送出。 */
    @Test
    fun registrationPointsOutMissingFields() {
        rule.runOnUiThread {
            state.account.logOut()
            state.account.googleUser = GoogleUser("ticket", "google@example.com", "谷歌測試")
            state.account.isBackFromGoogle = true
        }
        waitForText(rule.activity.getString(R.string.register_google_description))
        rule.onNodeWithText("google@example.com").assertExists()
        rule.onNodeWithText(rule.activity.getString(R.string.register_finish)).performScrollTo().performClick()
        waitForText(rule.activity.getString(R.string.fields_invalid))
        for (error in listOf(R.string.account_invalid, R.string.password_short, R.string.gender_required, R.string.birthday_invalid, R.string.phone_invalid)) {
            rule.onNodeWithText(rule.activity.getString(error)).assertExists()
        }
        rule.onNodeWithText(rule.activity.getString(R.string.email_invalid)).assertDoesNotExist()
        rule.runOnUiThread { state.account.googleUser = null }
    }

    /** 驗證碼不是六位數字時留在原地提示。 */
    @Test
    fun verificationNeedsSixDigits() {
        rule.runOnUiThread {
            state.account.logOut()
            state.account.pending = PendingAccount("someone", "password", "someone@example.com")
            state.account.isBackFromGoogle = true
        }
        waitForText("someone@example.com")
        rule.onNodeWithText(rule.activity.getString(R.string.activate)).performScrollTo().performClick()
        waitForText(rule.activity.getString(R.string.code_invalid))
        rule.runOnUiThread { state.account.pending = null }
    }

    /** 忘記密碼：信箱格式不對時留在原地提示，也能回到登入。 */
    @Test
    fun forgottenPasswordNeedsAnEmail() {
        rule.runOnUiThread {
            state.account.logOut()
            state.account.isBackFromGoogle = true
        }
        rule.waitUntilAtLeastOneExists(hasText(rule.activity.getString(R.string.forgot_password_link)), 15_000) // 等後端回覆開放的方式
        rule.onNodeWithText(rule.activity.getString(R.string.forgot_password_link)).performScrollTo().performClick()
        waitForText(rule.activity.getString(R.string.forgot_password_description))
        rule.onNodeWithText(rule.activity.getString(R.string.send_code)).performScrollTo().performClick()
        waitForText(rule.activity.getString(R.string.email_invalid))
        rule.onNodeWithText(rule.activity.getString(R.string.back_to_log_in)).performScrollTo().performClick()
        waitForText(rule.activity.getString(R.string.log_in_description))
    }

    /** 沒有登入時，訊息頁帶到登入；意見回報沒填內容時留在原地提示。 */
    @Test
    fun guidesGuestToMessagesAndFeedback() {
        rule.runOnUiThread { state.account.logOut() }
        rule.onNodeWithContentDescription("帳號選單", substring = true).performClick()
        rule.onNodeWithText("訊息").performClick()
        waitForText(rule.activity.getString(R.string.log_in_to_chat))
        rule.onNodeWithText(rule.activity.getString(R.string.log_in_or_register)).performClick()
        waitForText(rule.activity.getString(R.string.log_in_description))
        rule.onNodeWithContentDescription("返回").performClick()
        waitForText(rule.activity.getString(R.string.log_in_to_chat))
        rule.onNodeWithContentDescription("返回").performClick()
        waitForText("首頁")
        rule.onNodeWithContentDescription("帳號選單", substring = true).performClick()
        rule.onNodeWithText("意見回報").performClick()
        waitForText(rule.activity.getString(R.string.feedback_description))
        rule.onNodeWithText("送出").performScrollTo().performClick()
        waitForText(rule.activity.getString(R.string.feedback_required))
    }
}
