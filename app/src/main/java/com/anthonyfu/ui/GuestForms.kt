package com.anthonyfu.ui

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.data.Registration
import com.anthonyfu.model.parseBirthday
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.components.SegmentedChoice
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import kotlinx.coroutines.launch

private val ACCOUNT = Regex("""[A-Za-z0-9_.]{4,30}""")
private val PHONE = Regex("""\+?[0-9][0-9() -]{6,17}[0-9]""")
private val CODE = Regex("""\d{6}""")
private const val MIN_PASSWORD = 8
private const val MAX_EMAIL = 50
private const val MAX_ADDRESS = 100

/** 尚未登入：登入、註冊、註冊後輸入驗證碼，或忘記密碼。 */
@Composable
fun GuestForms(scroll: ScrollState) {
    val store = LocalApp.current.account
    var isRegistering by rememberSaveable { mutableStateOf(false) }
    var isForgetting by rememberSaveable { mutableStateOf(false) }
    /** 重設密碼的驗證碼寄到的信箱；還沒寄時為 null。 */
    var resetEmail by rememberSaveable { mutableStateOf<String?>(null) }
    val showsRegister = isRegistering || store.googleUser != null
    val toLogin = {
        isRegistering = false
        isForgetting = false
        resetEmail = null
        store.googleUser = null
        store.googleProblem = null
    }
    LaunchedEffect(Unit) { store.loadOptions() }
    // 換表單時從頭看起
    val current = when {
        store.pending != null -> "verify"
        showsRegister -> "register"
        resetEmail != null -> "reset"
        isForgetting -> "forgot"
        else -> "login"
    }
    var shown by rememberSaveable { mutableStateOf(current) }
    LaunchedEffect(current) {
        if (shown != current) scroll.scrollTo(0)
        shown = current
    }
    BackHandler(current != "login") {
        when (current) {
            "verify" -> store.pending = null
            "reset" -> resetEmail = null
            else -> toLogin()
        }
    }
    when (current) {
        "verify" -> {
            PageTitle(R.string.verify_email, R.string.verify_description)
            VerifyForm()
        }
        "register" -> {
            PageTitle(R.string.register, if (store.googleUser == null) R.string.register_description else R.string.register_google_description)
            RegisterForm(toLogin) {
                isRegistering = true
                store.googleUser = null
            }
        }
        "reset" -> {
            PageTitle(R.string.forgot_password, R.string.reset_password_description)
            ResetForm(resetEmail.orEmpty()) { resetEmail = null }
        }
        "forgot" -> {
            PageTitle(R.string.forgot_password, R.string.forgot_password_description)
            ForgotForm(toLogin) { resetEmail = it }
        }
        else -> {
            PageTitle(R.string.log_in, R.string.log_in_description)
            LoginForm({ isRegistering = true }) { isForgetting = true }
        }
    }
}

@Composable
internal fun FormCard(content: @Composable () -> Unit) {
    ArtCard(Modifier.widthIn(max = 480.dp)) {
        Column(Modifier.padding(24.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { content() }
    }
}

@Composable
private fun LoginForm(onRegister: () -> Unit, onForgot: () -> Unit) {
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
        store.googleProblem = null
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

    FormCard {
        Field(R.string.account, account, null, type = KeyboardType.Ascii, content = ContentType.Username) { account = it }
        Field(
            R.string.password, password, null, type = KeyboardType.Password, content = ContentType.Password,
            imeAction = ImeAction.Go, onSubmit = ::submit,
        ) { password = it }
        (message ?: store.googleProblem)?.let { Problem(it) }
        SealButton(stringResource(if (isBusy) R.string.logging_in else R.string.log_in), Modifier.fillMaxWidth(), onClick = ::submit)
        if (store.options?.google == true) GoogleButton()
        TextButton(onRegister) { Text(stringResource(R.string.no_account), color = LocalPalette.current.seal) }
        if (store.options?.email == true) {
            TextButton(onForgot) { Text(stringResource(R.string.forgot_password_link), color = LocalPalette.current.seal) }
        }
    }
}

/** 用 Google 註冊時信箱不能改，填完就開通；用信箱註冊則要再輸入驗證碼。 */
@Composable
private fun RegisterForm(onLogin: () -> Unit, onUseEmail: () -> Unit) {
    val store = LocalApp.current.account
    val palette = LocalPalette.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val google = store.googleUser
    val invalid = stringResource(R.string.fields_invalid)
    var account by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") } // 不寫進系統保存的狀態
    var again by remember { mutableStateOf("") }
    var name by rememberSaveable(google) { mutableStateOf(google?.name.orEmpty()) }
    var gender by rememberSaveable { mutableStateOf("") }
    var birthday by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable(google) { mutableStateOf(google?.email.orEmpty()) }
    var address by rememberSaveable { mutableStateOf("") }
    /** 按過註冊後才顯示欄位錯誤，剛打開時不會滿江紅。 */
    var showsErrors by rememberSaveable { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val accountError = R.string.account_invalid.takeIf { !ACCOUNT.matches(account.trim()) }
    val passwordError = R.string.password_short.takeIf { password.length < MIN_PASSWORD }
    val againError = R.string.password_differs.takeIf { again != password }
    val genderError = R.string.gender_required.takeIf { gender.isEmpty() }
    val birthDate = parseBirthday(birthday)
    val birthdayError = R.string.birthday_invalid.takeIf { birthDate == null }
    val phoneError = R.string.phone_invalid.takeIf { !PHONE.matches(phone.trim()) }
    val emailError = emailError(email.trim())

    fun submit() {
        if (isBusy) return
        val errors = listOf(accountError, passwordError, againError, nameError(name), genderError, birthdayError, phoneError, emailError)
        showsErrors = errors.any { it != null }
        message = invalid.takeIf { showsErrors }
        if (showsErrors) return
        focus.clearFocus()
        isBusy = true
        scope.launch {
            val form = Registration(account.trim(), password, name.trim(), gender, phone.trim(), email.trim(), birthDate.toString(), address.trim())
            message = if (google == null) store.register(form) else store.registerWithGoogle(google.ticket, form)
            isBusy = false
        }
    }

    val isClosed = google == null && store.options?.email == false
    FormCard {
        if (isClosed) {
            Text(
                stringResource(if (store.options?.google == true) R.string.register_email_closed else R.string.register_closed),
                style = ArtText.link, color = palette.ink2,
            )
        } else {
            Field(R.string.account, account, null, accountError.takeIf { showsErrors }, KeyboardType.Ascii, ContentType.NewUsername) { account = it }
            Field(R.string.password, password, null, passwordError.takeIf { showsErrors }, KeyboardType.Password, ContentType.NewPassword) { password = it }
            Field(R.string.password_again, again, null, againError.takeIf { showsErrors }, KeyboardType.Password, ContentType.NewPassword) { again = it }
            Field(R.string.name, name, null, nameError(name).takeIf { showsErrors }, content = ContentType.PersonFullName) { name = it }
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.gender), style = ArtText.caption, color = palette.ink2)
                val labels = mapOf("m" to stringResource(R.string.male), "f" to stringResource(R.string.female))
                SegmentedChoice(labels.keys.toList(), labels::getValue, gender) { gender = it }
                if (showsErrors && genderError != null) Text(stringResource(genderError), style = ArtText.caption, color = palette.danger)
            }
            Field(R.string.birthday, birthday, stringResource(R.string.birthday_hint), birthdayError.takeIf { showsErrors }, KeyboardType.Number) { birthday = it }
            Field(R.string.phone, phone, null, phoneError.takeIf { showsErrors }, KeyboardType.Phone, ContentType.PhoneNumber) { phone = it }
            Field(
                R.string.email, email, null, emailError.takeIf { showsErrors }, KeyboardType.Email, ContentType.EmailAddress,
                isReadOnly = google != null,
            ) { email = it.take(MAX_EMAIL) }
            Field(R.string.address, address, null, content = ContentType.AddressStreet, imeAction = ImeAction.Done) { address = it.take(MAX_ADDRESS) }
            Text(stringResource(R.string.register_agree), style = ArtText.caption, color = palette.ink3)
            message?.let { Problem(it) }
            val label = if (isBusy) R.string.processing else if (google == null) R.string.register_submit else R.string.register_finish
            SealButton(stringResource(label), Modifier.fillMaxWidth(), onClick = ::submit)
        }
        if (google == null) {
            if (store.options?.google == true) GoogleButton()
            TextButton(onLogin) { Text(stringResource(R.string.has_account), color = palette.seal) }
        } else {
            TextButton(onUseEmail) { Text(stringResource(R.string.use_email), color = palette.ink2) }
        }
    }
}

/** 輸入信箱收到的驗證碼；成功後帳號開通並登入。 */
@Composable
private fun VerifyForm() {
    val store = LocalApp.current.account
    val palette = LocalPalette.current
    val scope = rememberCoroutineScope()
    val invalid = stringResource(R.string.code_invalid)
    val resent = stringResource(R.string.resent)
    var code by rememberSaveable { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun run(done: String? = null, work: suspend () -> String?) {
        if (isBusy) return
        isBusy = true
        message = null
        scope.launch {
            message = work() ?: done
            isBusy = false
        }
    }

    fun submit() {
        if (CODE.matches(code.trim())) run { store.verify(code.trim()) } else message = invalid
    }

    FormCard {
        Text(store.pending?.email.orEmpty(), style = ArtText.link)
        Field(
            R.string.code, code, null, type = KeyboardType.Number, content = ContentType.SmsOtpCode,
            imeAction = ImeAction.Go, onSubmit = ::submit,
        ) { code = it }
        message?.let { if (it == resent) Notice(it, palette.seal) else Problem(it) }
        SealButton(stringResource(if (isBusy) R.string.processing else R.string.activate), Modifier.fillMaxWidth(), onClick = ::submit)
        TextButton({ run(resent) { store.resendCode() } }) { Text(stringResource(R.string.resend), color = palette.ink2) }
        TextButton({ store.pending = null }) { Text(stringResource(R.string.back), color = palette.ink2) }
    }
}

/** 忘記密碼的第一步：輸入信箱，寄出驗證碼。 */
@Composable
private fun ForgotForm(onLogin: () -> Unit, onSent: (String) -> Unit) {
    val store = LocalApp.current.account
    val palette = LocalPalette.current
    val scope = rememberCoroutineScope()
    val invalid = stringResource(R.string.email_invalid)
    var email by rememberSaveable { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (isBusy) return
        val address = email.trim()
        message = invalid.takeIf { emailError(address) != null }
        if (message != null) return
        isBusy = true
        scope.launch {
            message = store.forgotPassword(address)
            isBusy = false
            if (message == null) onSent(address)
        }
    }

    FormCard {
        Field(
            R.string.email, email, null, type = KeyboardType.Email, content = ContentType.EmailAddress,
            imeAction = ImeAction.Go, onSubmit = ::submit,
        ) { email = it.take(MAX_EMAIL) }
        message?.let { Problem(it) }
        SealButton(stringResource(if (isBusy) R.string.processing else R.string.send_code), Modifier.fillMaxWidth(), onClick = ::submit)
        Text(stringResource(R.string.forgot_password_artist), style = ArtText.caption, color = palette.ink3)
        TextButton(onLogin) { Text(stringResource(R.string.back_to_log_in), color = palette.seal) }
    }
}

/** 忘記密碼的第二步：驗證碼正確就換成新密碼並登入。 */
@Composable
private fun ResetForm(email: String, onChangeEmail: () -> Unit) {
    val store = LocalApp.current.account
    val palette = LocalPalette.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val resent = stringResource(R.string.resent)
    var code by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") } // 不寫進系統保存的狀態
    var again by remember { mutableStateOf("") }
    var showsErrors by rememberSaveable { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val codeError = R.string.code_invalid.takeIf { !CODE.matches(code.trim()) }
    val passwordError = R.string.password_short.takeIf { password.length < MIN_PASSWORD }
    val againError = R.string.password_differs.takeIf { again != password }

    fun run(done: String? = null, work: suspend () -> String?) {
        if (isBusy) return
        focus.clearFocus()
        isBusy = true
        message = null
        scope.launch {
            message = work() ?: done
            isBusy = false
        }
    }

    fun submit() {
        showsErrors = listOf(codeError, passwordError, againError).any { it != null }
        if (showsErrors) message = null else run { store.resetPassword(email, code.trim(), password) }
    }

    FormCard {
        Text(email, style = ArtText.link)
        Field(R.string.code, code, null, codeError.takeIf { showsErrors }, KeyboardType.Number, ContentType.SmsOtpCode) { code = it }
        Field(R.string.new_password, password, null, passwordError.takeIf { showsErrors }, KeyboardType.Password, ContentType.NewPassword) { password = it }
        Field(
            R.string.new_password_again, again, null, againError.takeIf { showsErrors }, KeyboardType.Password, ContentType.NewPassword,
            imeAction = ImeAction.Go, onSubmit = ::submit,
        ) { again = it }
        message?.let { if (it == resent) Notice(it, palette.seal) else Problem(it) }
        SealButton(stringResource(if (isBusy) R.string.processing else R.string.reset_password), Modifier.fillMaxWidth(), onClick = ::submit)
        TextButton({ run(resent) { store.forgotPassword(email) } }) { Text(stringResource(R.string.resend), color = palette.ink2) }
        TextButton(onChangeEmail) { Text(stringResource(R.string.change_email), color = palette.ink2) }
    }
}

/** 顏色依 Google 的品牌規範，不隨色調改變。 */
@Composable
private fun GoogleButton() {
    val store = LocalApp.current.account
    val browser = LocalUriHandler.current
    val noBrowser = stringResource(R.string.no_browser)
    OutlinedButton(
        {
            try {
                browser.openUri(store.googleUrl())
            } catch (_: IllegalArgumentException) { // Compose 把 ActivityNotFoundException 包成這個
                store.googleProblem = noBrowser
            } catch (_: ActivityNotFoundException) {
                store.googleProblem = noBrowser
            }
        },
        Modifier.fillMaxWidth().heightIn(min = 44.dp),
        colors = ButtonDefaults.outlinedButtonColors(Color.White, Color(0xFF1F1F1F)),
        border = BorderStroke(1.dp, Color(0xFF747775)),
    ) {
        Icon(painterResource(R.drawable.ic_google), null, Modifier.size(20.dp), Color.Unspecified)
        Text(stringResource(R.string.use_google), Modifier.padding(start = 10.dp))
    }
}

@Composable
internal fun Problem(message: String) = Notice(message, LocalPalette.current.danger)

@Composable
private fun Notice(message: String, color: Color) {
    Text(message, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, style = ArtText.link, color = color)
}

/** 帳號相關頁面的輸入框。 */
@Composable
internal fun Field(
    label: Int, value: String, note: String?, error: Int? = null,
    type: KeyboardType = KeyboardType.Text, content: ContentType? = null, isReadOnly: Boolean = false,
    imeAction: ImeAction = ImeAction.Next, onSubmit: (() -> Unit)? = null, onChange: (String) -> Unit,
) {
    val text = error?.let { stringResource(it) } ?: note
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value, onChange,
        Modifier.fillMaxWidth().semantics { if (content != null) contentType = content },
        readOnly = isReadOnly,
        label = { Text(stringResource(label)) },
        supportingText = text?.let { { Text(it) } },
        isError = error != null, singleLine = true,
        visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = if (type == KeyboardType.Text) null else false, keyboardType = type, imeAction = imeAction),
        keyboardActions = if (onSubmit != null) KeyboardActions { onSubmit() } else KeyboardActions(onDone = { focus.clearFocus() }),
    )
}
