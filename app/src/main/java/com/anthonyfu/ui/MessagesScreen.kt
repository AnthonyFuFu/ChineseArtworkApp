package com.anthonyfu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.anthonyfu.R
import com.anthonyfu.data.Conversation
import com.anthonyfu.data.reasonOfFailure
import com.anthonyfu.model.ChatMessage
import com.anthonyfu.model.ChatRoom
import com.anthonyfu.model.formatChatTime
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.ArtField
import com.anthonyfu.ui.components.Avatar
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.IconAction
import com.anthonyfu.ui.components.LoadMessage
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAX_TEXT = 1000

/** 對話清單；沒有登入時引導登入。 */
@Composable
fun MessagesScreen(onOpen: (ChatRoom) -> Unit, onLogIn: () -> Unit, onArtists: () -> Unit) {
    val chat = LocalApp.current.chat
    val scope = rememberCoroutineScope()
    SignedIn(onLogIn) {
        val rooms = chat.rooms
        when {
            rooms == null -> LoadMessage(chat.failure) { scope.launch { chat.refresh() } }
            rooms.isEmpty() -> {
                val isArtist = LocalApp.current.account.member?.isArtist == true
                Blank(stringResource(if (isArtist) R.string.no_messages_artist else R.string.no_messages)) {
                    if (!isArtist) SealButton(stringResource(R.string.find_artist), onClick = onArtists)
                }
            }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Gutter), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(rooms, { it.id }) { RoomCard(it, Modifier.readable()) { onOpen(it) } }
            }
        }
    }
}

/** 平板上限制寬度並置中，方便閱讀。 */
private fun Modifier.readable() = fillMaxWidth().wrapContentWidth().widthIn(max = 720.dp).fillMaxWidth()

@Composable
private fun SignedIn(onLogIn: () -> Unit, content: @Composable () -> Unit) {
    val account = LocalApp.current.account
    when {
        account.member != null -> content()
        account.isRestoring -> LoadMessage(null) {}
        else -> Blank(stringResource(R.string.log_in_to_chat)) { SealButton(stringResource(R.string.log_in_or_register), onClick = onLogIn) }
    }
}

@Composable
private fun Blank(text: String, action: @Composable ColumnScope.() -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(24.dp, 64.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
        Text(text, Modifier.widthIn(max = 420.dp), LocalPalette.current.ink2, textAlign = TextAlign.Center)
        action()
    }
}

@Composable
private fun RoomCard(room: ChatRoom, modifier: Modifier, onOpen: () -> Unit) {
    val palette = LocalPalette.current
    ArtCard(modifier, onOpen) {
        Row(Modifier.padding(16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Avatar(room.name, room.avatarUrl, 48.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(room.name, style = ArtText.brush, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(room.lastText, color = palette.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatChatTime(room.lastTime), style = ArtText.caption, color = palette.ink3)
            }
            UnreadBadge(room.unread)
        }
    }
}

/** 未讀數；沒有未讀時不佔空間。 */
@Composable
fun UnreadBadge(count: Int, modifier: Modifier = Modifier) {
    if (count == 0) return
    val palette = LocalPalette.current
    val label = stringResource(R.string.unread_count, count)
    Text(
        if (count > 99) "99+" else "$count",
        modifier.semantics { contentDescription = label }.background(palette.seal, CircleShape).widthIn(min = 20.dp).padding(6.dp, 1.dp),
        palette.onSeal, 12.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp, textAlign = TextAlign.Center,
    )
}

/** 對方的名字，當作頁面標題；還在載入時為 null。 */
@Composable
fun chatTitle(roomId: Int, artistId: Int): String? {
    val app = LocalApp.current
    return app.chat.rooms?.find { it.id == roomId }?.name ?: app.content.residents.items.find { it.id == artistId }?.name
}

/** 一段對話。roomId 為 0 代表從藝術家頁過來，還不知道有沒有對話；workId 是要詢問的作品，沒有時為 0。 */
@Composable
fun ChatScreen(roomId: Int, artistId: Int, workId: Int, onLogIn: () -> Unit) = SignedIn(onLogIn) {
    val app = LocalApp.current
    val chat = app.chat
    val member = app.account.member
    if (artistId != 0 && roomId == 0) LoadOnEnter(app.content.residents)
    when {
        roomId == 0 && member?.isArtist == true -> Blank(stringResource(R.string.chat_members_only))
        roomId == 0 && !app.content.residents.isReady -> LoadMessage(app.content.residents.failure, app.content.residents::load)
        roomId == 0 && chat.rooms == null -> {
            val scope = rememberCoroutineScope()
            LoadMessage(chat.failure) { scope.launch { chat.refresh() } }
        }
        else -> Thread(roomId, artistId, workId)
    }
}

@Composable
private fun Thread(knownRoomId: Int, artistId: Int, workId: Int) {
    val app = LocalApp.current
    val chat = app.chat
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val artist = app.content.residents.items.find { it.id == artistId }
    /** 第一次傳訊息後建立的對話。 */
    var createdId by rememberSaveable { mutableIntStateOf(0) }
    val roomId = listOf(knownRoomId, createdId).firstOrNull { it != 0 } ?: chat.rooms?.find { it.artistId == artistId }?.id
    val conversation = remember(roomId) { roomId?.let { id -> Conversation { after, before -> chat.messages(id, after, before) } } }

    var asksWork by rememberSaveable { mutableStateOf(workId != 0) }
    val work = artist?.works?.find { it.id == workId }?.takeIf { asksWork }
    /** 還沒改過時為 null，以詢問作品的句子開頭。 */
    var edited by rememberSaveable { mutableStateOf<String?>(null) }
    val draft = edited ?: work?.let { stringResource(R.string.buy_message, it.title) }.orEmpty()
    var isSending by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(conversation, lifecycle) {
        if (conversation == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                conversation.update()
                delay(Conversation.INTERVAL_MS)
            }
        }
    }

    fun send() {
        val text = draft.trim()
        if (text.isEmpty() || isSending) return
        isSending = true
        problem = null
        scope.launch {
            problem = reasonOfFailure {
                val sent = if (roomId != null && work == null) chat.reply(roomId, text) else chat.contact(artistId, text, work?.id)
                conversation?.add(listOf(sent.message))
                createdId = sent.roomId
                asksWork = false
                edited = ""
            }
            isSending = false
            if (problem == null) chat.refresh()
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f)) {
            when {
                conversation == null && artist == null -> Blank(stringResource(R.string.resident_missing))
                conversation == null -> Blank(stringResource(R.string.first_message, artist?.name.orEmpty()))
                conversation.messages == null -> LoadMessage(conversation.failure) { scope.launch { conversation.update() } }
                else -> MessageList(conversation)
            }
        }
        if (conversation != null || artist != null) Column(Modifier.padding(Gutter, 10.dp).readable(), Arrangement.spacedBy(8.dp)) {
            if (work != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.asking_work, work.title), Modifier.weight(1f), style = ArtText.link, color = LocalPalette.current.seal)
                    IconAction(R.drawable.ic_close, stringResource(R.string.drop_work)) {
                        edited = draft // 已經打好的字留著
                        asksWork = false
                    }
                }
            }
            problem?.let { Problem(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                ArtField(
                    draft, { edited = it.take(MAX_TEXT) }, stringResource(R.string.message_hint), Modifier.weight(1f),
                    imeAction = ImeAction.Default, maxLines = 5, // Enter 換行，按「送出」才傳
                ) {}
                SealButton(stringResource(if (isSending) R.string.sending else R.string.send), isEnabled = draft.isNotBlank() && !isSending, onClick = ::send)
            }
        }
    }
}

/** 由下往上排，打開時就停在最新的一則。 */
@Composable
private fun MessageList(conversation: Conversation) {
    val scope = rememberCoroutineScope()
    val state = rememberLazyListState()
    val messages = conversation.messages.orEmpty().asReversed()
    LaunchedEffect(messages.firstOrNull()?.id) { state.scrollToItem(0) }
    LazyColumn(
        Modifier.fillMaxSize(), state, PaddingValues(Gutter), reverseLayout = true,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
    ) {
        items(messages, { it.id }) { Bubble(it, Modifier.readable()) }
        if (conversation.hasEarlier) item("earlier") {
            Box(Modifier.fillMaxWidth(), Alignment.Center) {
                TextButton({ scope.launch { conversation.loadEarlier() } }) {
                    Text(stringResource(R.string.earlier_messages), color = LocalPalette.current.seal)
                }
            }
        }
    }
}

@Composable
private fun Bubble(message: ChatMessage, modifier: Modifier) {
    val palette = LocalPalette.current
    val side = if (message.isMine) Alignment.End else Alignment.Start
    val ink = if (message.isMine) palette.onSeal else palette.ink
    Column(modifier, Arrangement.spacedBy(4.dp), side) {
        Column(
            Modifier.fillMaxWidth(0.82f).wrapContentWidth(side)
                .background(if (message.isMine) palette.seal else palette.surface, RoundedCornerShape(16.dp)).padding(14.dp, 10.dp),
        ) {
            message.artwork?.let { Text(stringResource(R.string.asking_work, it), color = ink, style = ArtText.caption, fontWeight = FontWeight.Bold) }
            SelectionContainer { Text(message.text, color = ink) }
        }
        Text(formatChatTime(message.time), Modifier.padding(horizontal = 4.dp), style = ArtText.caption, color = palette.ink3)
    }
}
