package com.anthonyfu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.model.Article
import com.anthonyfu.ui.components.ArticleCard
import com.anthonyfu.ui.components.ArticleTag
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.CardShape
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.RemoteImage
import com.anthonyfu.ui.components.SectionHead
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette

/** 文章所屬的欄位；兩個欄位目前共用同一份文章。 */
enum class ArticleCollection(val label: Int) { NEWS(R.string.news), FEATURED(R.string.featured) }

/** 文章詳細頁，下方列出其他三篇。 */
@Composable
fun ArticleScreen(id: Int, collection: ArticleCollection, onOpen: (Article) -> Unit) {
    val remote = LocalApp.current.content.articles
    val article = remote.items.find { it.id == id }
    val others = remote.items.filter { it.id != id }.take(3)
    LoadOnEnter(remote)
    CardGrid(280.dp, bottomPadding = 32.dp) {
        loadState(remote)
        if (article != null) fullWidth { ArticleBody(article) }
        if (others.isNotEmpty()) {
            fullWidth { SectionHead("MORE", stringResource(R.string.others, stringResource(collection.label))) }
            items(others) { ArticleCard(it) { onOpen(it) } }
        }
    }
}

@Composable
private fun ArticleBody(article: Article) {
    val palette = LocalPalette.current
    Column(Modifier.padding(horizontal = 4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ArticleTag(article.type, onImage = false)
            Text(article.formattedDate, style = ArtText.caption, color = palette.ink3)
        }
        Text(article.title, Modifier.padding(top = 16.dp).semantics { heading() }, style = ArtText.title, fontSize = 29.sp)
        Text(article.summary, Modifier.padding(top = 18.dp), palette.ink2, 17.sp, lineHeight = 1.75.em)
        if (article.imageUrl != null) {
            RemoteImage(
                article.imageUrl,
                Modifier.padding(top = 28.dp).fillMaxWidth().aspectRatio(4 / 3f).clip(CardShape).background(palette.surfaceSunken),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 32.dp), color = palette.hairline)
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(26.dp)) {
                for (paragraph in article.body) {
                    Text(paragraph, style = ArtText.brush, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 1.9.em)
                }
            }
        }
    }
}
