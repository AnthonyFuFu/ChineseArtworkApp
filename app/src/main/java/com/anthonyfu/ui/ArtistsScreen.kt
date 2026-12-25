package com.anthonyfu.ui

import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.ArtistPeriod
import com.anthonyfu.model.SitePage
import com.anthonyfu.ui.components.ArtistCard
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.FilterTabs
import com.anthonyfu.ui.components.HeroPanel
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.SectionHead
import com.anthonyfu.ui.components.SiteFooter
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.LocalApp

/** 藝術家名錄，可依時期篩選。 */
@Composable
fun ArtistsScreen(onOpenPage: (SitePage) -> Unit) {
    val router = LocalApp.current.router
    val remote = LocalApp.current.content.artists
    val selected = router.artistPeriod
    val all = stringResource(R.string.all)
    LoadOnEnter(remote)
    CardGrid(320.dp) {
        fullWidth {
            HeroPanel(
                R.string.artists_hero_tag, R.string.artists_hero_title,
                R.string.artists_hero_description, R.string.artists_hero_glyph,
            )
        }
        fullWidth { SectionHead("ARTISTS", stringResource(R.string.artists)) }
        fullWidth {
            FilterTabs(listOf(null) + ArtistPeriod.entries, { it?.label ?: all }, selected) { router.artistPeriod = it }
        }
        loadState(remote)
        items(remote.items.filter { selected == null || it.period == selected }) { ArtistCard(it) }
        fullWidth { SiteFooter(onOpenPage) }
    }
}
