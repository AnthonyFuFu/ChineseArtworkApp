package com.anthonyfu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.anthonyfu.R
import com.anthonyfu.data.ApiClient
import com.anthonyfu.data.DictionarySection
import com.anthonyfu.data.Remote
import com.anthonyfu.model.Article
import com.anthonyfu.model.ArticleType
import com.anthonyfu.model.Artist
import com.anthonyfu.model.ArtistPeriod
import com.anthonyfu.model.Artwork
import com.anthonyfu.model.ResidentArtist
import com.anthonyfu.model.SitePage
import com.anthonyfu.model.firstCharacter
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.Pigment
import com.anthonyfu.ui.theme.fixedBrush
import com.anthonyfu.ui.theme.heroBackground

/** 後端的圖片；沒有路徑或下載失敗時留白，露出底下的替代畫面。 */
@Composable
fun RemoteImage(path: String?, modifier: Modifier) {
    if (path != null) AsyncImage(ApiClient.imageUrl(path), null, modifier, contentScale = ContentScale.Crop)
}

// 橫幅

/** 橫幅上的標籤、標題與說明；首頁輪播與各頁橫幅共用。 */
@Composable
fun HeroText(subtitle: String?, title: String, description: String?) {
    val isNarrow = LocalConfiguration.current.screenWidthDp < 360
    if (subtitle != null) {
        Text(
            subtitle,
            Modifier.padding(bottom = 14.dp)
                .background(Color.White.copy(alpha = 0.16f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 5.dp),
            Color.White, 14.sp, lineHeight = 20.sp,
        )
    }
    Text(title, Modifier.semantics { heading() }, style = ArtText.title, fontSize = if (isNarrow) 29.sp else 34.sp, color = Color.White)
    if (description != null) {
        Text(description, Modifier.padding(top = 12.dp), Color.White.copy(alpha = 0.86f), 16.sp)
    }
}

@Composable
fun HeroPanel(subtitle: Int, title: Int, description: Int, glyph: Int) {
    val palette = LocalPalette.current
    Box(Modifier.fillMaxWidth().heightIn(min = 360.dp).clip(CardShape).heroBackground(palette).border(1.dp, palette.heroEdge, CardShape)) {
        Text(
            stringResource(glyph), Modifier.align(Alignment.CenterEnd).clearAndSetSemantics {},
            style = fixedBrush(230.dp, FontWeight.Black), color = Color.White.copy(alpha = 0.1f),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(24.dp)) {
            HeroText(stringResource(subtitle), stringResource(title), stringResource(description))
        }
    }
}

// 載入狀態

/** 畫面出現時開始載入，或重試先前的失敗。 */
@Composable
fun LoadOnEnter(vararg remotes: Remote<*>) {
    LaunchedEffect(Unit) { remotes.forEach { it.load() } }
}

/** 載入中或載入失敗；已載入時不佔空間。 */
fun LazyGridScope.loadState(remote: Remote<*>) {
    if (!remote.isReady) fullWidth { LoadMessage(remote.failure, remote::load) }
}

/** failure 是失敗的原因，null 代表還在載入。 */
@Composable
fun LoadMessage(failure: String?, onRetry: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier.fillMaxWidth().padding(24.dp, 48.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
    ) {
        if (failure == null) CircularProgressIndicator(Modifier.size(32.dp), palette.seal, 3.dp)
        Text(
            failure ?: stringResource(R.string.loading), Modifier.widthIn(max = 420.dp),
            color = palette.ink2, textAlign = TextAlign.Center,
        )
        if (failure != null) SealButton(stringResource(R.string.reload), onClick = onRetry)
    }
}

// 卡片

/** 標籤；疊在圖片上時加一層底色，確保看得清楚。 */
@Composable
fun Tag(text: String, color: Color, onImage: Boolean, modifier: Modifier = Modifier) {
    val surface = LocalPalette.current.surface.copy(alpha = 0.9f)
    Text(
        text,
        modifier.background(if (onImage) color.copy(alpha = 0.08f).compositeOver(surface) else color.copy(alpha = 0.13f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        color, 12.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp,
    )
}

@Composable
fun ArticleTag(type: ArticleType, onImage: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val color = when { // 黑金色調只以文字區分類型，不另外加色
        palette.isDark -> palette.sealStrong
        type == ArticleType.EVENT -> Color(0xffc56a00)
        type == ArticleType.NEWS -> Color(0xff0a66d6)
        type == ArticleType.EXHIBITION -> Color(0xff8e3fc0)
        else -> Color(0xff23863d)
    }
    Tag(type.label, color, onImage, modifier)
}

@Composable
fun ArticleCard(article: Article, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val palette = LocalPalette.current
    ArtCard(modifier, onOpen) {
        Column {
            Box {
                if (article.imageUrl != null) {
                    RemoteImage(article.imageUrl, Modifier.fillMaxWidth().aspectRatio(1.6f).background(palette.surfaceSunken))
                }
                ArticleTag(article.type, true, Modifier.padding(12.dp))
            }
            Column(Modifier.padding(20.dp)) {
                Text(article.formattedDate, style = ArtText.caption, color = palette.ink3)
                Text(article.title, Modifier.padding(top = 6.dp, bottom = 8.dp), style = ArtText.brush)
                Text(article.summary, color = palette.ink2, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.weight(1f, fill = false).heightIn(min = 16.dp))
                ArrowText(article.linkText ?: stringResource(R.string.read_more))
            }
        }
    }
}

@Composable
fun ArtistCard(artist: Artist) {
    val palette = LocalPalette.current
    val portrait = when (artist.period) {
        ArtistPeriod.ANCIENT -> listOf(palette.heroFrom, palette.heroTo)
        ArtistPeriod.MODERN -> listOf(palette.heroGlow2, lerp(palette.heroGlow2, Color.Black, 0.32f))
        ArtistPeriod.CONTEMPORARY -> listOf(Color(0xff3f7f6e), Color(0xff23493f))
    }
    ArtCard(Modifier.fillMaxWidth()) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            // 沒有肖像時以姓氏大字呈現
            Box(Modifier.width(112.dp).fillMaxHeight().background(Brush.linearGradient(portrait)), Alignment.Center) {
                Text(
                    firstCharacter(artist.name), Modifier.clearAndSetSemantics {},
                    style = fixedBrush(64.dp, FontWeight.Black), color = Pigment.slip,
                )
                Box(Modifier.matchParentSize()) { RemoteImage(artist.imageUrl, Modifier.fillMaxSize()) }
            }
            Column(Modifier.weight(1f).heightIn(min = 150.dp).padding(20.dp), Arrangement.spacedBy(4.dp)) {
                artist.era?.let { Text(it, style = ArtText.caption, color = palette.ink3) }
                Text(artist.name, style = ArtText.brush, fontSize = 21.sp)
                artist.field?.let { Text(it, style = ArtText.link, fontSize = 14.sp, color = palette.seal) }
                artist.bio?.let { Text(it, Modifier.padding(top = 4.dp), color = palette.ink2) }
                if (artist.works.isNotEmpty()) {
                    Text(
                        stringResource(R.string.works, artist.works.joinToString("") { "《$it》" }),
                        Modifier.padding(top = 8.dp), style = ArtText.brush, fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

/** 駐站藝術家的名片，整張都能點開介紹頁。 */
@Composable
fun ResidentCard(artist: ResidentArtist, onOpen: () -> Unit) {
    val palette = LocalPalette.current
    ArtCard(Modifier.fillMaxWidth(), onOpen) {
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Avatar(artist.name, artist.imageUrl, 68.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(artist.name, style = ArtText.brush, fontSize = 21.sp)
                if (artist.styleNames.isNotEmpty()) Text(artist.styleNames, style = ArtText.caption, color = palette.ink2)
                Text(artist.worksSummary, style = ArtText.link, fontSize = 14.sp, color = palette.seal)
            }
        }
    }
}

@Composable
fun ArtworkCard(artwork: Artwork) {
    val palette = LocalPalette.current
    val cover = when (artwork.categoryCode) {
        "calligraphy" -> listOf(Color(0xff3a332d), Color(0xff171310)) // 墨
        "seal" -> listOf(Color(0xffa5402f), Color(0xff6b2219)) // 朱砂
        "ceramics" -> listOf(Color(0xff9dbbb0), Color(0xff5f877a)) // 青瓷
        "sculpture" -> listOf(Color(0xffb98f4d), Color(0xff7a5826)) // 木
        else -> listOf(Color(0xff4a5560), Color(0xff232a31)) // 繪畫：黛
    }
    ArtCard(Modifier.fillMaxWidth()) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Brush.linearGradient(cover)), Alignment.Center) {
                // 沒有圖片或下載失敗時才看得到題簽
                TitleSlip(artwork.title)
                RemoteImage(artwork.imageUrl, Modifier.fillMaxSize())
                Tag(artwork.categoryName, palette.ink, true, Modifier.align(Alignment.TopStart).padding(12.dp))
            }
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(4.dp)) {
                artwork.era?.let { Text(it, style = ArtText.caption, color = palette.ink3) }
                Text(artwork.title, style = ArtText.brush, fontSize = 19.sp)
                Text(artwork.creator, color = palette.ink2)
                if (artwork.details.isNotEmpty()) {
                    Text(artwork.details, Modifier.padding(top = 4.dp), style = ArtText.caption, color = palette.ink3)
                }
            }
        }
    }
}

/** 直書的題簽，像線裝書封面。 */
@Composable
fun BoxScope.TitleSlip(title: String) {
    val vertical = title.codePoints().toArray().joinToString("\n") { String(Character.toChars(it)) }
    Text(
        vertical,
        Modifier.align(Alignment.Center).background(Pigment.slip).padding(4.dp)
            .border(1.dp, Pigment.ink.copy(alpha = 0.35f)).padding(9.dp, 14.dp).clearAndSetSemantics {},
        style = fixedBrush(20.dp), color = Pigment.ink, textAlign = TextAlign.Center,
    )
}

// 頁尾

@Composable
fun SiteFooter(onOpenPage: (SitePage) -> Unit, onFeedback: () -> Unit) {
    val palette = LocalPalette.current
    val router = LocalApp.current.router
    val content = LocalApp.current.content
    val sitePages = LocalApp.current.sitePages
    LoadOnEnter(content.artworks)
    ArtCard(Modifier.fillMaxWidth().padding(top = 32.dp)) {
        Column(Modifier.padding(24.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                BrandMark(44.dp)
                Column {
                    Text(stringResource(R.string.app_name), style = ArtText.brush)
                    Text(stringResource(R.string.slogan), style = ArtText.caption, color = palette.ink3)
                }
            }
            Row(Modifier.padding(top = 24.dp), Arrangement.spacedBy(16.dp)) {
                FooterColumn(R.string.explore) {
                    FooterLink(stringResource(R.string.artworks_hero_tag)) { router.showArtworks() }
                    for (category in content.artworkCategories) FooterLink(category.label) { router.showArtworks(category) }
                }
                FooterColumn(R.string.about_artists) {
                    FooterLink(stringResource(R.string.artists_hero_tag)) { router.showArtists() }
                    for (period in ArtistPeriod.entries) {
                        FooterLink(stringResource(R.string.period_artists, period.label)) { router.showArtists(period) }
                    }
                    FooterLink(stringResource(R.string.dictionary_link)) { router.showDictionary() }
                    FooterLink(stringResource(R.string.poetry_link)) { router.showDictionary(DictionarySection.POETRY) }
                    FooterLink(stringResource(R.string.couplets)) { router.showDictionary(DictionarySection.COUPLETS) }
                    FooterLink(stringResource(R.string.aliases)) { router.showDictionary(DictionarySection.ALIASES) }
                }
            }
            Text(stringResource(R.string.about_us), Modifier.padding(top = 24.dp), style = ArtText.link)
            val links = sitePages.map { it.title to { onOpenPage(it) } } + (stringResource(R.string.feedback) to onFeedback)
            for (pair in links.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    for ((title, open) in pair) Box(Modifier.weight(1f)) { FooterLink(title, open) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 20.dp), color = palette.hairline)
            Text(stringResource(R.string.copyright), style = ArtText.caption, color = palette.ink3)
        }
    }
}

@Composable
private fun RowScope.FooterColumn(title: Int, links: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.weight(1f)) {
        Text(stringResource(title), style = ArtText.link)
        links()
    }
}

@Composable
private fun FooterLink(text: String, onClick: () -> Unit) {
    Text(text, Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), color = LocalPalette.current.ink2)
}

// 空白時的提示

/** 標題、說明與可以直接點的例子；shortcuts 放在例子下方。 */
@Composable
fun Prompt(title: String, description: Int, examples: List<String>, onExample: (String) -> Unit, shortcuts: @Composable () -> Unit = {}) {
    val palette = LocalPalette.current
    Column(
        Modifier.fillMaxWidth().padding(top = 72.dp, bottom = 24.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
    ) {
        Text(title, style = ArtText.brush, fontSize = 22.sp, textAlign = TextAlign.Center)
        Text(stringResource(description), style = ArtText.caption, color = palette.ink3, textAlign = TextAlign.Center)
        Row(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
            for (example in examples) {
                Text(
                    example,
                    Modifier.clip(CircleShape).background(palette.surface).border(1.dp, palette.hairline, CircleShape)
                        .clickable { onExample(example) }.padding(15.dp, 11.dp),
                    style = ArtText.brush, fontSize = 16.sp, maxLines = 1,
                )
            }
        }
        shortcuts()
    }
}
