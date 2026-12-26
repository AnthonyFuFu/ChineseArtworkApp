package com.anthonyfu.ui.dictionary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.model.AliasGroup
import com.anthonyfu.model.SiteSearch
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.ArtField
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.components.SealPills
import com.anthonyfu.ui.components.ToolBar
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import kotlinx.coroutines.launch

/** 月份雅稱：依月份瀏覽，輸入文字時查全部；點一個就帶到字典，開啟落款時接在落款的後面。 */
@Composable
fun AliasScreen() {
    val app = LocalApp.current
    val palette = LocalPalette.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val state = rememberLazyGridState()
    val remote = app.content.aliases
    val groups = remote.items
    val hasSignature = (app.router.adjustedGrid ?: app.preferences.gridDefaults).hasSignature
    var text by rememberSaveable { mutableStateOf("") }
    /** 選過的月份，null 為還沒選，看第一個。 */
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val periods = remember(groups) { groups.map { it.period }.distinct() }
    /** 正在看的月份；輸入文字時查全部，為 null。 */
    val period = if (text.isBlank()) chosen ?: periods.firstOrNull() else null
    val results = remember(groups, period, text) {
        if (period == null) SiteSearch(text).aliases(groups) else groups.filter { it.period == period }
    }

    LoadOnEnter(remote)
    Column {
        ToolBar {
            ArtField(
                text,
                {
                    text = it
                    scope.launch { state.scrollToItem(0) }
                },
                stringResource(R.string.alias_search_hint), Modifier.fillMaxWidth(), imeAction = ImeAction.Search,
            ) { focus.clearFocus() }
            if (periods.isNotEmpty()) {
                SealPills(periods, { it }, { it == period }) {
                    chosen = it
                    text = ""
                    focus.clearFocus()
                    scope.launch { state.scrollToItem(0) }
                }
            }
        }
        CardGrid(230.dp, Modifier.weight(1f), state, spacing = 12.dp) {
            fullWidth { PageTitle(R.string.aliases, if (hasSignature) R.string.aliases_signature_description else R.string.aliases_description) }
            loadState(remote)
            if (remote.isReady) {
                fullWidth {
                    val message = if (results.isEmpty()) stringResource(R.string.aliases_not_found) else stringResource(R.string.alias_count, results.sumOf { it.names.size })
                    Text(message, style = ArtText.caption, color = palette.ink3)
                }
            }
            for (group in results) {
                fullWidth(group.title) {
                    AliasCard(group) {
                        focus.clearFocus()
                        app.router.showDictionary()
                        if (hasSignature) {
                            app.signature.search(app.signature.query + it)
                            app.router.isSigning = true
                        } else {
                            app.characters.search(it)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AliasCard(group: AliasGroup, onWrite: (String) -> Unit) {
    val palette = LocalPalette.current
    ArtCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(10.dp)) {
            Text(group.title, Modifier.semantics { heading() }, style = ArtText.caption, color = palette.ink3)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((name, note) in group.names) {
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceSunken)
                            .clickable(onClickLabel = stringResource(R.string.write_alias)) { onWrite(name) }
                            .padding(14.dp, 9.dp),
                    ) {
                        Text(name, style = ArtText.brush, fontSize = 18.sp)
                        note?.let { Text(it, style = ArtText.caption, color = palette.ink3) }
                    }
                }
            }
        }
    }
}
