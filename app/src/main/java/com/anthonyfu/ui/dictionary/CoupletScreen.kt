package com.anthonyfu.ui.dictionary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.model.Couplet
import com.anthonyfu.model.SiteSearch
import com.anthonyfu.ui.components.ArrowText
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.ArtField
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.LimitedFontScale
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

/** 春聯選字：查春聯的文字，帶進字典的春聯紙；每個字的字形仍由使用者挑選。 */
@Composable
fun CoupletScreen() {
    val app = LocalApp.current
    val palette = LocalPalette.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val state = rememberLazyGridState()
    val remote = app.content.couplets
    val couplets = remote.items
    var text by rememberSaveable { mutableStateOf("") }
    /** 篩選的類別，null 為全部。 */
    var type by rememberSaveable { mutableStateOf<String?>(null) }
    /** 選來搭配的橫批，null 為不指定。 */
    var banner by rememberSaveable { mutableStateOf<String?>(null) }
    val results = remember(couplets, type, text) { SiteSearch(text).couplets(couplets, type) }
    val banners = remember(couplets) { couplets.filter { it.type == Couplet.BANNER_TYPE }.map { it.upper } }

    LoadOnEnter(remote)
    Column {
        ToolBar {
            ArtField(
                text,
                {
                    text = it
                    scope.launch { state.scrollToItem(0) }
                },
                stringResource(R.string.couplet_search_hint), Modifier.fillMaxWidth(), imeAction = ImeAction.Search,
            ) { focus.clearFocus() }
            val all = stringResource(R.string.all)
            if (couplets.isNotEmpty()) {
                SealPills(listOf(null) + couplets.map { it.type }.distinct(), { it ?: all }, { it == type }) {
                    type = it
                    scope.launch { state.scrollToItem(0) }
                }
            }
        }
        CardGrid(230.dp, Modifier.weight(1f), state, spacing = 12.dp) {
            fullWidth { PageTitle(R.string.couplets, R.string.couplets_description) }
            loadState(remote)
            // 結果裡有上下聯時，才需要選橫批
            if (banners.isNotEmpty() && results.any { it.lower != null }) {
                fullWidth {
                    Column {
                        Text(stringResource(R.string.pair_banner), style = ArtText.caption, color = palette.ink3)
                        val none = stringResource(R.string.no_banner)
                        SealPills(listOf(null) + banners, { it ?: none }, { it == banner }, brush = true) { banner = it }
                    }
                }
            }
            if (remote.isReady) {
                fullWidth {
                    val message = if (results.isEmpty()) stringResource(R.string.couplets_not_found) else stringResource(R.string.couplet_count, results.size)
                    Text(message, style = ArtText.caption, color = palette.ink3)
                }
            }
            items(results, key = { it.id }) { couplet ->
                CoupletCard(couplet, couplet.bannerWith(banner)) {
                    focus.clearFocus()
                    app.router.adjustedGrid = couplet.paper(app.router.adjustedGrid ?: app.preferences.gridDefaults, banner)
                    app.characters.search(couplet.queryText(banner))
                    app.router.showDictionary()
                }
            }
        }
    }
}

@Composable
private fun CoupletCard(couplet: Couplet, banner: String, onWrite: () -> Unit) {
    val palette = LocalPalette.current
    ArtCard(Modifier.fillMaxWidth(), onWrite) {
        Column(Modifier.padding(20.dp, 16.dp), Arrangement.spacedBy(4.dp)) {
            Text(couplet.type, style = ArtText.caption, color = palette.ink3)
            LimitedFontScale { // 七個字要留在同一行
                for (line in listOfNotNull(couplet.upper, couplet.lower)) {
                    Text(line, style = ArtText.brush, fontSize = 20.sp, letterSpacing = 0.08.em, lineHeight = 1.6.em)
                }
            }
            if (banner.isNotEmpty()) Text(stringResource(R.string.banner_is, banner), style = ArtText.caption, color = palette.ink3)
            couplet.note?.let { Text(it, style = ArtText.caption, color = palette.ink3) }
            ArrowText(stringResource(R.string.take_to_couplet), Modifier.padding(top = 6.dp))
        }
    }
}
