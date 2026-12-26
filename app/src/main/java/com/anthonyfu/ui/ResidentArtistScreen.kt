package com.anthonyfu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.model.ResidentArtist
import com.anthonyfu.model.ResidentWork
import com.anthonyfu.model.WorkSale
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.Avatar
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.RemoteImage
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.components.SectionHead
import com.anthonyfu.ui.components.Tag
import com.anthonyfu.ui.components.TitleSlip
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette

/** 駐站藝術家的介紹與作品；從這裡開始和藝術家對話，onContact 的作品為 null 時只是聯絡。 */
@Composable
fun ResidentArtistScreen(id: Int, onContact: (ResidentWork?) -> Unit) {
    val remote = LocalApp.current.content.residents
    val artist = remote.items.find { it.id == id }
    LoadOnEnter(remote)
    CardGrid(280.dp) {
        loadState(remote)
        if (artist != null) {
            fullWidth { Introduction(artist) { onContact(null) } }
            fullWidth { SectionHead("WORKS", stringResource(R.string.artworks)) }
            items(artist.works, { it.id }) { WorkCard(it) { onContact(it) } }
            if (artist.works.isEmpty()) fullWidth { Text(stringResource(R.string.resident_no_works), color = LocalPalette.current.ink2) }
        } else if (remote.isReady) {
            fullWidth {
                Text(
                    stringResource(R.string.resident_missing), Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    LocalPalette.current.ink2, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Introduction(artist: ResidentArtist, onContact: () -> Unit) {
    val palette = LocalPalette.current
    ArtCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            Avatar(artist.name, artist.imageUrl, 112.dp)
            Text(artist.name, Modifier.semantics { heading() }, style = ArtText.title, textAlign = TextAlign.Center)
            if (artist.styleNames.isNotEmpty()) Text(artist.styleNames, color = palette.ink2, textAlign = TextAlign.Center)
            artist.bio?.let { Text(it, color = palette.ink2) }
            SealButton(stringResource(R.string.contact_artist), Modifier.padding(top = 6.dp), onClick = onContact)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkCard(work: ResidentWork, onBuy: () -> Unit) {
    val palette = LocalPalette.current
    ArtCard(Modifier.fillMaxWidth()) {
        Column {
            Photos(work)
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(4.dp)) {
                Text(work.details, style = ArtText.caption, color = palette.ink3)
                Text(work.title, style = ArtText.brush, fontSize = 19.sp)
                work.dimension?.let { Text(it, style = ArtText.caption, color = palette.ink3) }
                Text(work.description, Modifier.padding(vertical = 4.dp), color = palette.ink2)
                if (work.sale == WorkSale.AVAILABLE) {
                    // 字級很大時按鈕換到下一行
                    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp)) {
                        Text(
                            work.formattedPrice.orEmpty(), Modifier.align(Alignment.CenterVertically).padding(end = 12.dp),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        )
                        val label = stringResource(R.string.buy_work, work.title)
                        SealButton(stringResource(R.string.buy), Modifier.semantics { contentDescription = label }, onClick = onBuy)
                    }
                } else {
                    Text(stringResource(if (work.sale == WorkSale.SOLD) R.string.sold else R.string.not_for_sale), style = ArtText.link, color = palette.ink3)
                }
            }
        }
    }
}

/** 可以左右滑動的照片；沒有照片或下載失敗時看得到題簽。 */
@Composable
private fun Photos(work: ResidentWork) {
    val palette = LocalPalette.current
    val pager = rememberPagerState { work.images.size }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f).background(Brush.linearGradient(listOf(Color(0xff3a332d), Color(0xff171310)))),
        Alignment.Center,
    ) {
        TitleSlip(work.title)
        if (work.images.isNotEmpty()) HorizontalPager(pager, Modifier.fillMaxSize()) { RemoteImage(work.images[it], Modifier.fillMaxSize()) }
        if (work.images.size > 1) {
            Tag(
                stringResource(R.string.photo_position, pager.currentPage + 1, work.images.size), palette.ink, true,
                Modifier.align(Alignment.BottomEnd).padding(12.dp),
            )
        }
    }
}
