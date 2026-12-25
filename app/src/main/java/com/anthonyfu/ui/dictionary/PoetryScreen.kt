package com.anthonyfu.ui.dictionary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.model.Poem
import com.anthonyfu.model.Poet
import com.anthonyfu.ui.components.ArtCard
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

/** 還沒選過朝代時先顯示的朝代。 */
private const val DEFAULT_DYNASTY = "唐"

/** 並排兩首詩所需的作者欄數。 */
private const val WIDE_COLUMNS = 6

private val POET_WIDTH = 104.dp

/** 依寬度排作者；寬到能並排兩首詩時取偶數欄，兩首才會剛好填滿。 */
private object PoetCells : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val count = maxOf(1, (availableSize + spacing) / (POET_WIDTH.roundToPx() + spacing))
        val cells = GridCells.Fixed(if (count >= WIDE_COLUMNS) count - count % 2 else count)
        return with(cells) { calculateCrossAxisCellSizes(availableSize, spacing) }
    }
}

/** 詩詞選字：選朝代、作者，點一首詩，把整首的字帶到字典。 */
@Composable
fun PoetryScreen() {
    val app = LocalApp.current
    val palette = LocalPalette.current
    val router = app.router
    val dynasties = app.content.dynasties.items
    val state = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val dynasty = dynasties.find { it.id == router.dynastyId } ?: dynasties.find { it.name == DEFAULT_DYNASTY } ?: dynasties.firstOrNull()
    val poet = dynasty?.authors?.let { authors -> authors.find { it.id == router.poetId } ?: authors.firstOrNull() }

    LoadOnEnter(app.content.dynasties)
    Column {
        if (dynasties.isNotEmpty()) {
            ToolBar {
                SealPills(dynasties, { it.name }, { it == dynasty }, brush = true) {
                    router.dynastyId = it.id
                    router.poetId = null
                    scope.launch { state.scrollToItem(0) }
                }
            }
        }
        CardGrid(POET_WIDTH, Modifier.weight(1f), state, spacing = 6.dp, cells = PoetCells) {
            fullWidth {
                Column {
                    PageTitle(R.string.poetry, R.string.poetry_description)
                    dynasty?.description?.let { Text(it, Modifier.padding(vertical = 4.dp), palette.ink3) }
                }
            }
            loadState(app.content.dynasties)
            items(dynasty?.authors.orEmpty()) { PoetButton(it, it == poet) { router.poetId = it.id } }
            if (poet != null) {
                fullWidth { PoetHead(poet) }
                // 寬度足夠時並排兩首
                items(poet.poems, span = { GridItemSpan(if (maxLineSpan >= WIDE_COLUMNS) maxLineSpan / 2 else maxLineSpan) }) { poem ->
                    PoemCard(poem) {
                        app.characters.search(poem.queryText)
                        router.showDictionary()
                    }
                }
            }
        }
    }
}

@Composable
private fun PoetButton(poet: Poet, isActive: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val label = stringResource(R.string.poem_count, poet.name, poet.poems.size)
    Row(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (isActive) palette.seal else palette.surfaceSunken)
            .clickable(onClick = onClick).semantics {
                contentDescription = label
                selected = isActive
            }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = if (isActive) palette.onSeal else palette.ink
        Text(poet.name, Modifier.weight(1f), color, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${poet.poems.size}", color = if (isActive) palette.onSeal else palette.ink3, fontSize = 12.sp)
    }
}

@Composable
private fun PoetHead(poet: Poet) {
    val palette = LocalPalette.current
    Column(Modifier.padding(top = 18.dp, bottom = 8.dp), Arrangement.spacedBy(6.dp)) {
        Text(poet.name, Modifier.semantics { heading() }, style = ArtText.brush, fontSize = 24.sp)
        if (poet.aliases.isNotEmpty()) Text(poet.aliases, style = ArtText.caption, color = palette.ink3)
        poet.description?.let { Text(it, color = palette.ink2) }
    }
}

@Composable
private fun PoemCard(poem: Poem, onWrite: () -> Unit) {
    val palette = LocalPalette.current
    ArtCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), onWrite) {
        Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(poem.title, Modifier.weight(1f), style = ArtText.brush)
                poem.category?.let { Text(it, style = ArtText.caption, color = palette.ink3) }
            }
            Text(poem.content, style = ArtText.brush, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 1.8.em)
            Text(stringResource(R.string.take_to_dictionary), style = ArtText.link, color = palette.seal)
        }
    }
}
