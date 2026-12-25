package com.anthonyfu.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.data.ApiClient
import com.anthonyfu.model.Member
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.Avatar
import com.anthonyfu.ui.components.AvatarEncoder
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import kotlinx.coroutines.launch
import java.io.IOException

private val EMAIL = Regex("""[^\s@]+@[^\s@]+""")
private const val MAX_DISPLAY_NAME = 20
private const val MAX_FULL_NAME = 40

private val MemberSaver = Saver<Member, String>({ ApiClient.json.encodeToString(it) }, { ApiClient.json.decodeFromString(it) })

private fun length(text: String) = text.codePointCount(0, text.length)

private fun displayNameError(name: String) = when {
    name.isBlank() -> R.string.display_name_required
    length(name.trim()) > MAX_DISPLAY_NAME -> R.string.display_name_long
    else -> null
}

private fun fullNameError(name: String) = if (length(name.trim()) > MAX_FULL_NAME) R.string.full_name_long else null

private fun emailError(email: String) = if (EMAIL.matches(email)) null else R.string.email_invalid

/** 編輯個人資料：頭像、顯示名稱、姓名、電子郵件。 */
@Composable
fun ProfileScreen() {
    val palette = LocalPalette.current
    val preferences = LocalApp.current.preferences
    val resolver = LocalContext.current.contentResolver
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable(stateSaver = MemberSaver) { mutableStateOf(preferences.member) }
    /** 按過儲存後才顯示欄位錯誤，剛打開時不會滿江紅。 */
    var showsErrors by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }

    fun edit(member: Member) {
        draft = member
        message = null
    }

    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            try {
                edit(draft.copy(avatar = AvatarEncoder.encode(resolver, uri)))
            } catch (_: IOException) {
                message = R.string.avatar_failed
            } catch (_: SecurityException) {
                message = R.string.avatar_failed
            }
        }
    }

    fun save() {
        val errors = listOf(displayNameError(draft.displayName), fullNameError(draft.fullName), emailError(draft.email))
        showsErrors = errors.any { it != null }
        if (showsErrors) return
        draft = draft.copy(displayName = draft.displayName.trim(), fullName = draft.fullName.trim())
        preferences.save(draft)
        focus.clearFocus()
        message = R.string.saved
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 32.dp)) {
        PageTitle(R.string.profile, R.string.profile_description)
        ArtCard {
            Column(Modifier.padding(24.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Avatar(draft, 132.dp)
                SealButton(stringResource(R.string.change_avatar), Modifier.padding(top = 8.dp)) {
                    picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                }
                if (draft.avatar != null) {
                    TextButton({ edit(draft.copy(avatar = null)) }) { Text(stringResource(R.string.remove_avatar), color = palette.ink3) }
                }
                Field(R.string.display_name, draft.displayName, displayNameError(draft.displayName).takeIf { showsErrors }) {
                    edit(draft.copy(displayName = it))
                }
                Field(R.string.full_name, draft.fullName, fullNameError(draft.fullName).takeIf { showsErrors }) {
                    edit(draft.copy(fullName = it))
                }
                Field(R.string.email, draft.email, emailError(draft.email).takeIf { showsErrors }, KeyboardType.Email) {
                    edit(draft.copy(email = it))
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SealButton(stringResource(R.string.save), onClick = ::save)
                    TextButton({ edit(preferences.member); showsErrors = false }, enabled = draft != preferences.member) {
                        Text(stringResource(R.string.discard))
                    }
                    message?.let {
                        Text(
                            stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = ArtText.link, color = if (it == R.string.saved) palette.seal else palette.danger,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Field(label: Int, value: String, error: Int?, type: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        supportingText = { Text(error?.let { stringResource(it) }.orEmpty()) },
        isError = error != null, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
    )
}
