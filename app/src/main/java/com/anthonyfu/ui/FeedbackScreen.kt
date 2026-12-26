package com.anthonyfu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import kotlinx.coroutines.launch

private const val MAX_CONTENT = 2000
private const val MAX_EMAIL = 100

/** 後端 API 的類型與顯示的名稱。 */
private val TYPES = listOf(
    "problem" to R.string.feedback_problem, "suggestion" to R.string.feedback_suggestion,
    "account" to R.string.feedback_account, "other" to R.string.feedback_other,
)

/** 寄給管理員的意見回報；不用登入。和藝術家聯絡請用訊息。 */
@Composable
fun FeedbackScreen() {
    val account = LocalApp.current.account
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val contentRequired = stringResource(R.string.feedback_required)
    val emailInvalid = stringResource(R.string.feedback_email_invalid)
    var type by rememberSaveable { mutableStateOf("problem") }
    var content by rememberSaveable { mutableStateOf("") }
    /** 還沒改過時為 null，登入的人先帶入信箱。 */
    var typedEmail by rememberSaveable { mutableStateOf<String?>(null) }
    val email = typedEmail ?: account.member?.email.orEmpty()
    var isBusy by remember { mutableStateOf(false) }
    var isSent by rememberSaveable { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (isBusy) return
        problem = when {
            content.isBlank() -> contentRequired
            email.isNotBlank() && emailError(email.trim()) != null -> emailInvalid
            else -> null
        }
        if (problem != null) return
        focus.clearFocus()
        isBusy = true
        scope.launch {
            problem = account.sendFeedback(type, content, email.trim())
            isBusy = false
            if (problem == null) {
                content = ""
                isSent = true
            }
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()).imePadding().padding(start = Gutter, end = Gutter, bottom = 32.dp)) {
        PageTitle(R.string.feedback, R.string.feedback_description)
        FormCard {
            if (isSent) {
                Text(stringResource(R.string.feedback_sent), style = ArtText.brush)
                Text(stringResource(R.string.feedback_sent_description), color = LocalPalette.current.ink2)
                SealButton(stringResource(R.string.feedback_again)) { isSent = false }
                return@FormCard
            }
            Column(Modifier.fillMaxWidth().selectableGroup()) {
                for ((value, label) in TYPES) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).selectable(type == value, role = Role.RadioButton) { type = value },
                        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
                    ) {
                        RadioButton(type == value, null)
                        Text(stringResource(label))
                    }
                }
            }
            OutlinedTextField(
                content, { content = it.take(MAX_CONTENT) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.feedback_content)) },
                supportingText = { Text(stringResource(R.string.feedback_hint)) },
                minLines = 5, maxLines = 12,
            )
            Field(
                R.string.feedback_email, email, stringResource(R.string.feedback_email_note),
                type = KeyboardType.Email, content = ContentType.EmailAddress, imeAction = ImeAction.Done,
            ) { typedEmail = it.take(MAX_EMAIL) }
            problem?.let { Problem(it) }
            SealButton(stringResource(if (isBusy) R.string.sending else R.string.send), Modifier.fillMaxWidth(), onClick = ::submit)
        }
    }
}
