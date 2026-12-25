package com.anthonyfu.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.SiteSearch
import com.anthonyfu.ui.components.ArtField
import com.anthonyfu.ui.components.ArtistCard
import com.anthonyfu.ui.components.ArtworkCard
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.Prompt
import com.anthonyfu.ui.components.SectionHead
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette

private val EXAMPLES = listOf("蘇軾", "北宋", "故宮")

/** 站內搜尋：找藝術家與藝術品。 */
@Composable
fun SearchScreen() {
    val content = LocalApp.current.content
    val focus = LocalFocusManager.current
    var keyword by rememberSaveable { mutableStateOf("") }
    val search = remember(keyword) { SiteSearch(keyword) }
    val artists = remember(search, content.artists.items) { search.artists(content.artists.items) }
    val artworks = remember(search, content.artworks.items) { search.artworks(content.artworks.items) }

    LoadOnEnter(content.artists, content.artworks)
    Column {
        ArtField(
            keyword, { keyword = it }, stringResource(R.string.search_hint),
            Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, bottom = 8.dp),
            R.drawable.ic_search, ImeAction.Search,
        ) { focus.clearFocus() }
        CardGrid(320.dp, Modifier.weight(1f)) {
            if (search.isEmpty) {
                fullWidth {
                    Prompt(stringResource(R.string.search_title), R.string.search_description, EXAMPLES, { keyword = it })
                }
                return@CardGrid
            }
            // 其中一份失敗時，另一份的結果仍可使用
            loadState(content.artists)
            loadState(content.artworks)
            if (artists.isNotEmpty()) {
                fullWidth { SectionHead("ARTISTS", stringResource(R.string.artists_found, artists.size)) }
                items(artists) { ArtistCard(it) }
            }
            if (artworks.isNotEmpty()) {
                fullWidth { SectionHead("COLLECTION", stringResource(R.string.artworks_found, artworks.size)) }
                items(artworks) { ArtworkCard(it) }
            }
            if (artists.isEmpty() && artworks.isEmpty() && content.artists.isReady && content.artworks.isReady) {
                fullWidth {
                    Text(
                        stringResource(R.string.nothing_found), Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        LocalPalette.current.ink2, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
