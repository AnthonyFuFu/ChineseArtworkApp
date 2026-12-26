package com.anthonyfu.ui

import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.SitePage
import com.anthonyfu.ui.components.ArtworkCard
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.FilterTabs
import com.anthonyfu.ui.components.HeroPanel
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.SectionHead
import com.anthonyfu.ui.components.SiteFooter
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.LocalApp

/** 藝術品收藏，可依分類篩選。 */
@Composable
fun ArtworksScreen(onOpenPage: (SitePage) -> Unit, onFeedback: () -> Unit) {
    val router = LocalApp.current.router
    val content = LocalApp.current.content
    val selected = router.artworkCategory
    val all = stringResource(R.string.all)
    LoadOnEnter(content.artworks)
    CardGrid(260.dp) {
        fullWidth {
            HeroPanel(
                R.string.artworks_hero_tag, R.string.artworks_hero_title,
                R.string.artworks_hero_description, R.string.seal_mark,
            )
        }
        fullWidth { SectionHead("COLLECTION", stringResource(R.string.artworks)) }
        fullWidth {
            FilterTabs(listOf(null) + content.artworkCategories, { it?.label ?: all }, selected) { router.artworkCategory = it }
        }
        loadState(content.artworks)
        items(content.artworks.items.filter { selected == null || it.category == selected }) { ArtworkCard(it) }
        fullWidth { SiteFooter(onOpenPage, onFeedback) }
    }
}
