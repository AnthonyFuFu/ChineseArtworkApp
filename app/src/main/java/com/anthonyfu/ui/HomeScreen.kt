package com.anthonyfu.ui

import android.animation.ValueAnimator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.model.Article
import com.anthonyfu.model.Banner
import com.anthonyfu.model.SitePage
import com.anthonyfu.ui.components.ArticleCard
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.CardShape
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.HeroText
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.RemoteImage
import com.anthonyfu.ui.components.SectionHead
import com.anthonyfu.ui.components.SiteFooter
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.Pigment
import com.anthonyfu.ui.theme.heroBackground
import kotlinx.coroutines.delay

private const val BANNER_INTERVAL_MS = 7000L

/** 首頁：輪播、最新消息、精選專題。 */
@Composable
fun HomeScreen(onOpen: (Article, ArticleCollection) -> Unit, onOpenPage: (SitePage) -> Unit, onFeedback: () -> Unit) {
    val content = LocalApp.current.content
    val articles = content.articles.items
    LoadOnEnter(content.banners, content.articles)
    CardGrid(280.dp) {
        fullWidth {
            BannerCarousel(content.banners.items, articles) { onOpen(it, ArticleCollection.NEWS) }
        }
        fullWidth { SectionHead("NEWS", stringResource(R.string.news)) }
        loadState(content.articles)
        if (articles.isNotEmpty()) fullWidth {
            Row(
                Modifier.bleed(Gutter).horizontalScroll(rememberScrollState()).padding(horizontal = Gutter).height(IntrinsicSize.Max),
                Arrangement.spacedBy(16.dp),
            ) {
                for (article in articles) {
                    ArticleCard(article, Modifier.width(300.dp).fillMaxHeight()) { onOpen(article, ArticleCollection.NEWS) }
                }
            }
        }
        fullWidth { SectionHead("FEATURED", stringResource(R.string.featured)) }
        items(articles) { ArticleCard(it) { onOpen(it, ArticleCollection.FEATURED) } }
        fullWidth { SiteFooter(onOpenPage, onFeedback) }
    }
}

/** 往左右各多佔 inset，讓橫向清單捲到螢幕邊緣。 */
private fun Modifier.bleed(inset: Dp) = layout { measurable, constraints ->
    val extra = inset.roundToPx()
    val row = measurable.measure(Constraints.fixedWidth(constraints.maxWidth + extra * 2))
    layout(constraints.maxWidth, row.height) { row.place(-extra, 0) }
}

/** 每 7 秒換一頁，手動滑動後重新計時；系統關閉動畫時不自動換頁。 */
@Composable
private fun BannerCarousel(banners: List<Banner>, articles: List<Article>, onOpen: (Article) -> Unit) {
    val pager = rememberPagerState { banners.size }
    LaunchedEffect(pager.settledPage, banners.size, pager.isScrollInProgress) {
        if (banners.size < 2 || pager.isScrollInProgress || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        delay(BANNER_INTERVAL_MS)
        pager.animateScrollToPage((pager.settledPage + 1) % banners.size)
    }
    // 矮螢幕上縮短橫幅，下方的消息才看得到
    val base = (LocalConfiguration.current.screenHeightDp * 0.7f).dp.coerceIn(320.dp, 500.dp)
    // 系統字級放大時跟著加高，文字才不會被切掉
    val height = base * (1 + (LocalDensity.current.fontScale - 1).coerceAtLeast(0f) * 0.75f)
    val palette = LocalPalette.current
    Box(Modifier.height(height).clip(CardShape).heroBackground(palette).border(1.dp, palette.heroEdge, CardShape)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            val banner = banners[page]
            BannerSlide(banner, articles.find { it.id == banner.newsId }, onOpen)
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp), Arrangement.spacedBy(6.dp)) {
            repeat(banners.size) { index ->
                val isCurrent = index == pager.currentPage
                Box(Modifier.size(if (isCurrent) 22.dp else 7.dp, 7.dp).background(Color.White.copy(alpha = if (isCurrent) 1f else 0.5f), CircleShape))
            }
        }
    }
}

/** 對應的文章不存在或還沒載入時，不顯示按鈕。 */
@Composable
private fun BannerSlide(banner: Banner, article: Article?, onOpen: (Article) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        RemoteImage(banner.imageUrl, Modifier.fillMaxSize())
        val shade = Brush.verticalGradient(
            0.3f to Color.Transparent, 0.55f to Color.Black.copy(alpha = 0.18f), 1f to Color.Black.copy(alpha = 0.62f),
        )
        Column(
            Modifier.fillMaxSize().background(shade).padding(start = 24.dp, end = 24.dp, bottom = 68.dp),
            Arrangement.Bottom,
        ) {
            HeroText(banner.subtitle, banner.title, banner.description)
            if (article != null) {
                Text(
                    stringResource(R.string.arrow, banner.buttonText ?: stringResource(R.string.learn_more)),
                    Modifier.padding(top = 24.dp).clip(CircleShape).background(LocalPalette.current.heroButton)
                        .clickable { onOpen(article) }.padding(22.dp, 12.dp),
                    Pigment.ink, 16.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp,
                )
            }
        }
    }
}
