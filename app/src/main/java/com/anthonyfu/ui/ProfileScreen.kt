package com.anthonyfu.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.data.ApiClient
import com.anthonyfu.model.Member
import com.anthonyfu.model.SealKind
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.Avatar
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.ImageEncoder
import com.anthonyfu.ui.components.LoadMessage
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.components.drawSeal
import com.anthonyfu.ui.components.remoteBitmap
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.Pigment
import kotlinx.coroutines.launch
import java.io.IOException

private val EMAIL = Regex("""[^\s@]+@[^\s@]+""")
private const val MAX_NAME = 45

/** 後端 API 的頭像名稱，與 SealKind.slot 並列。 */
private const val AVATAR = "avatar"

private fun nameError(name: String) = when {
    name.isBlank() -> R.string.name_required
    name.trim().let { it.codePointCount(0, it.length) } > MAX_NAME -> R.string.name_long
    else -> null
}

private fun emailError(email: String) = if (EMAIL.matches(email)) null else R.string.email_invalid

/** 沒有登入時是登入表單；登入後可以編輯個人資料、頭像與印章。 */
@Composable
fun ProfileScreen() {
    val account = LocalApp.current.account
    val member = account.member
    LaunchedEffect(Unit) { account.restore() } // 開啟 App 時連不上，進來時再試一次
    Column(Modifier.verticalScroll(rememberScrollState()).imePadding().padding(start = Gutter, end = Gutter, bottom = 32.dp)) {
        when {
            member != null -> {
                PageTitle(R.string.profile, R.string.profile_description)
                Editor(member)
            }
            account.isRestoring -> LoadMessage(false) {}
            else -> {
                PageTitle(R.string.log_in, R.string.log_in_description)
                LoginForm()
            }
        }
    }
}

@Composable
private fun LoginForm() {
    val store = LocalApp.current.account
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val required = stringResource(R.string.credentials_required)
    var account by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") } // 不寫進系統保存的狀態
    var isBusy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (isBusy) return
        if (account.isBlank() || password.isEmpty()) {
            message = required
            return
        }
        focus.clearFocus()
        isBusy = true
        message = null
        scope.launch {
            message = store.logIn(account.trim(), password)
            isBusy = false
        }
    }

    ArtCard(Modifier.widthIn(max = 480.dp)) {
        Column(Modifier.padding(24.dp), Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                account, { account = it }, Modifier.fillMaxWidth().semantics { contentType = ContentType.Username },
                label = { Text(stringResource(R.string.account)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                password, { password = it }, Modifier.fillMaxWidth().semantics { contentType = ContentType.Password },
                label = { Text(stringResource(R.string.password)) }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions { submit() },
            )
            message?.let { Problem(it) }
            SealButton(stringResource(if (isBusy) R.string.logging_in else R.string.log_in), Modifier.fillMaxWidth(), onClick = ::submit)
        }
    }
}

@Composable
private fun Problem(message: String) {
    Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = ArtText.link, color = LocalPalette.current.danger)
}

@Composable
private fun Editor(member: Member) {
    val palette = LocalPalette.current
    val account = LocalApp.current.account
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val unreadable = stringResource(R.string.image_failed)
    /** 正在選圖片的位置；選圖片時 App 可能被系統收掉，所以要保存。 */
    var picking by rememberSaveable { mutableStateOf(AVATAR) }
    var busySlot by remember { mutableStateOf<String?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }

    fun change(slot: String, block: suspend () -> String?) {
        busySlot = slot
        problem = null
        scope.launch {
            problem = try {
                block()
            } catch (_: IOException) {
                unreadable
            } catch (_: SecurityException) {
                unreadable
            }
            busySlot = null
        }
    }

    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        val slot = picking
        if (uri != null) change(slot) {
            account.upload(slot, if (slot == AVATAR) ImageEncoder.avatar(resolver, uri) else ImageEncoder.seal(resolver, uri))
        }
    }
    val pick = { slot: String ->
        if (busySlot == null) {
            picking = slot
            picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        }
    }
    val remove = { slot: String -> if (busySlot == null) change(slot) { account.removeImage(slot) } }

    ArtCard {
        Column {
            Column(Modifier.padding(24.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Column(Modifier.alpha(if (busySlot == AVATAR) 0.5f else 1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(member, 132.dp)
                    SealButton(stringResource(R.string.change_avatar), Modifier.padding(top = 16.dp)) { pick(AVATAR) }
                    if (member.avatarUrl != null) {
                        TextButton({ remove(AVATAR) }) { Text(stringResource(R.string.remove_avatar), color = palette.ink3) }
                    }
                }
                problem?.takeIf { picking == AVATAR }?.let { Problem(it) }
                TextFields(member)
            }
            HorizontalDivider(color = palette.hairline)
            Column(Modifier.padding(24.dp)) {
                Text(stringResource(R.string.seals), Modifier.semantics { heading() }, style = ArtText.brush, fontSize = 20.sp)
                Text(stringResource(R.string.seals_description), Modifier.padding(top = 4.dp, bottom = 16.dp), style = ArtText.caption, color = palette.ink3)
                BoxWithConstraints {
                    val columns = if (maxWidth >= 520.dp) 4 else 2
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        for (kinds in SealKind.entries.chunked(columns)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                for (kind in kinds) {
                                    SealSlot(kind, member.seals[kind], busySlot == kind.slot, Modifier.weight(1f), { pick(kind.slot) }) { remove(kind.slot) }
                                }
                            }
                        }
                    }
                }
                problem?.takeIf { picking != AVATAR }?.let { Problem(it) }
            }
        }
    }
}

/** 一方印章：目前的圖片，以及上傳、更換與移除。 */
@Composable
private fun SealSlot(kind: SealKind, path: String?, isBusy: Boolean, modifier: Modifier, onPick: () -> Unit, onRemove: () -> Unit) {
    val palette = LocalPalette.current
    val action = stringResource(if (path == null) R.string.upload else R.string.replace)
    val removal = stringResource(R.string.remove)
    val bitmap = ApiClient.imageUrl(path)?.let { remoteBitmap(it) }
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.alpha(if (isBusy) 0.5f else 1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(104.dp).background(Pigment.sheet, shape).border(1.dp, palette.hairline, shape).padding(10.dp)) {
            if (bitmap != null) drawSeal(bitmap, center, size)
        }
        Text(kind.label, Modifier.padding(top = 10.dp), style = ArtText.link)
        Text(kind.hint, style = ArtText.caption, color = palette.ink3, textAlign = TextAlign.Center)
        FlowRow(horizontalArrangement = Arrangement.Center) {
            TextButton(onPick, Modifier.semantics { contentDescription = action + kind.label }) { Text(action, color = palette.seal) }
            if (path != null) {
                TextButton(onRemove, Modifier.semantics { contentDescription = removal + kind.label }) { Text(removal, color = palette.ink3) }
            }
        }
    }
}

@Composable
private fun ColumnScope.TextFields(member: Member) {
    val palette = LocalPalette.current
    val account = LocalApp.current.account
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.saved)
    var name by rememberSaveable(member.account) { mutableStateOf(member.name) }
    var email by rememberSaveable(member.account) { mutableStateOf(member.email) }
    /** 按過儲存後才顯示欄位錯誤，剛打開時不會滿江紅。 */
    var showsErrors by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    fun save() {
        showsErrors = nameError(name) != null || emailError(email) != null
        if (showsErrors || isBusy) return
        focus.clearFocus()
        isBusy = true
        message = null
        scope.launch {
            val problem = account.save(name.trim(), email)
            if (problem == null) name = name.trim()
            message = problem ?: saved
            isBusy = false
        }
    }

    Field(R.string.account, member.account, stringResource(if (member.isArtist) R.string.account_artist else R.string.account_member), isReadOnly = true) {}
    Field(
        R.string.name, name, if (member.canRename) null else stringResource(R.string.name_fixed),
        nameError(name).takeIf { showsErrors }, isReadOnly = !member.canRename,
    ) { name = it; message = null }
    Field(R.string.email, email, null, emailError(email).takeIf { showsErrors }, KeyboardType.Email) { email = it; message = null }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        SealButton(stringResource(R.string.save), onClick = ::save)
        TextButton(
            { name = member.name; email = member.email; showsErrors = false; message = null },
            enabled = name != member.name || email != member.email,
        ) { Text(stringResource(R.string.discard)) }
    }
    message?.let {
        Text(
            it, Modifier.align(Alignment.Start).semantics { liveRegion = LiveRegionMode.Polite },
            style = ArtText.link, color = if (it == saved) palette.seal else palette.danger,
        )
    }
}

@Composable
private fun Field(
    label: Int, value: String, note: String?, error: Int? = null,
    type: KeyboardType = KeyboardType.Text, isReadOnly: Boolean = false, onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(),
        readOnly = isReadOnly,
        label = { Text(stringResource(label)) },
        supportingText = { Text(error?.let { stringResource(it) } ?: note.orEmpty()) },
        isError = error != null, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
    )
}
