package com.anthonyfu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.anthonyfu.R
import com.anthonyfu.data.ChatMessage
import com.anthonyfu.data.ChatStore
import com.anthonyfu.model.firstCharacter
import com.anthonyfu.ui.components.ArtField
import com.anthonyfu.ui.components.IconAction
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.fixedBrush

/** 客服對話。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatSheet(onClose: () -> Unit) {
    val palette = LocalPalette.current
    val chat = LocalApp.current.chat
    val state = rememberLazyListState()
    var draft by rememberSaveable { mutableStateOf("") }
    val send = {
        chat.send(draft)
        draft = ""
    }
    LaunchedEffect(chat.messages.size) { state.animateScrollToItem(chat.messages.lastIndex) }
    ModalBottomSheet(
        onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface, dragHandle = null,
    ) {
        // 面板是獨立的視窗，狀態列圖示的深淺要另外跟著色調
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !palette.isDark
        }
        Box(Modifier.fillMaxWidth().background(palette.seal), Alignment.Center) {
            Text(stringResource(R.string.agent, ChatStore.AGENT_NAME), color = palette.onSeal, fontWeight = FontWeight.Bold)
            Box(Modifier.align(Alignment.CenterEnd)) {
                IconAction(R.drawable.ic_close, stringResource(R.string.close), palette.onSeal, onClose)
            }
        }
        LazyColumn(Modifier.fillMaxWidth().height(360.dp).weight(1f, fill = false), state, PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(chat.messages) { Bubble(it) }
        }
        Row(Modifier.padding(12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            ArtField(draft, { draft = it }, stringResource(R.string.message_hint), Modifier.weight(1f), imeAction = ImeAction.Send, onSubmit = send)
            SealButton(stringResource(R.string.send), onClick = send)
        }
    }
}

@Composable
private fun Bubble(message: ChatMessage) {
    val palette = LocalPalette.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp, if (message.fromUser) Alignment.End else Alignment.Start)) {
        if (!message.fromUser) {
            Box(Modifier.size(38.dp).background(palette.surfaceSunken, CircleShape).clearAndSetSemantics {}, Alignment.Center) {
                Text(firstCharacter(ChatStore.AGENT_NAME), style = fixedBrush(18.dp), color = palette.seal)
            }
        }
        Text(
            message.text,
            Modifier.widthIn(max = 260.dp)
                .background(if (message.fromUser) palette.seal else palette.surfaceSunken, RoundedCornerShape(14.dp)).padding(12.dp, 8.dp),
            if (message.fromUser) palette.onSeal else palette.ink,
        )
    }
}
