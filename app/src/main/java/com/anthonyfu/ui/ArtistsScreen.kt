package com.anthonyfu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.ArtistPeriod
import com.anthonyfu.model.ResidentArtist
import com.anthonyfu.model.SitePage
import com.anthonyfu.ui.components.ArtistCard
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.FilterTabs
import com.anthonyfu.ui.components.HeroPanel
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.ResidentCard
import com.anthonyfu.ui.components.SectionHead
import com.anthonyfu.ui.components.SiteFooter
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette

/** 可以聯絡的駐站藝術家，以及可依時期篩選的歷代名家。 */
@Composable
fun ArtistsScreen(onOpenResident: (ResidentArtist) -> Unit, onOpenPage: (SitePage) -> Unit, onFeedback: () -> Unit) {
    val router = LocalApp.current.router
    val residents = LocalApp.current.content.residents
    val remote = LocalApp.current.content.artists
    val selected = router.artistPeriod
    val all = stringResource(R.string.all)
    LoadOnEnter(remote, residents)
    CardGrid(320.dp) {
        fullWidth {
            HeroPanel(
                R.string.artists_hero_tag, R.string.artists_hero_title,
                R.string.artists_hero_description, R.string.artists_hero_glyph,
            )
        }
        if (residents.items.isNotEmpty()) {
            fullWidth {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHead("RESIDENT ARTISTS", stringResource(R.string.residents))
                    Text(stringResource(R.string.residents_description), color = LocalPalette.current.ink2)
                }
            }
            items(residents.items) { ResidentCard(it) { onOpenResident(it) } }
        }
        fullWidth { SectionHead("ARTISTS", stringResource(R.string.masters)) }
        fullWidth {
            FilterTabs(listOf(null) + ArtistPeriod.entries, { it?.label ?: all }, selected) { router.artistPeriod = it }
        }
        loadState(remote)
        items(remote.items.filter { selected == null || it.period == selected }) { ArtistCard(it) }
        fullWidth { SiteFooter(onOpenPage, onFeedback) }
    }
}
