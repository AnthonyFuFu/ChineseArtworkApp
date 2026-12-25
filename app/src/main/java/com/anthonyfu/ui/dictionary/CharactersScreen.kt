package com.anthonyfu.ui.dictionary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.data.DictionarySection
import com.anthonyfu.model.Glyph
import com.anthonyfu.ui.components.ArrowText
import com.anthonyfu.ui.components.ArtField
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.CharacterTile
import com.anthonyfu.ui.components.GlyphTile
import com.anthonyfu.ui.components.LoadMessage
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.components.Prompt
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.components.SealPills
import com.anthonyfu.ui.components.ToolBar
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.fixedBrush

private val EXAMPLES = listOf("永字八法", "天地玄黃", "上善若水")

/** 書法字典：輸入一句話，為每個字挑字形，排進集字格。 */
@Composable
fun CharactersScreen() {
    val app = LocalApp.current
    val store = app.characters
    val router = app.router
    val focus = LocalFocusManager.current
    BackHandler(router.isGridShowing) { router.isGridOpen = false }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sheet = rememberGridSheet(maxHeight, maxWidth)
        val titleEndInset = if (maxHeight < 400.dp) 36.dp else 0.dp // 矮螢幕上把手就在標題旁邊，標題要讓開
        Column {
            SearchBar()
            CharacterList(Modifier.weight(1f), 88.dp + sheet.visibleHeight, titleEndInset)
        }
        if (router.isGridOpen) {
            GridPanel(
                store.selections, router.adjustedGrid ?: app.preferences.gridDefaults, sheet,
                onChange = { router.adjustedGrid = it }, onClose = { router.isGridOpen = false },
            )
        } else {
            GridHandle(Modifier.align(Alignment.CenterEnd)) {
                focus.clearFocus()
                router.isGridOpen = true
            }
        }
    }
}

@Composable
private fun SearchBar() {
    val store = LocalApp.current.characters
    val styles = LocalApp.current.content.scriptStyles
    val focus = LocalFocusManager.current
    // 按下「查字」才送出，輸入法選字途中不會一直換結果
    var draft by rememberSaveable { mutableStateOf(store.query) }
    // 部首或詩詞帶來新的文字時跟著更新
    var shownQuery by rememberSaveable { mutableStateOf(store.query) }
    LaunchedEffect(store.query) {
        if (shownQuery != store.query) draft = store.query
        shownQuery = store.query
    }
    val search = {
        store.search(draft)
        focus.clearFocus()
    }
    LaunchedEffect(store.isReady) { styles.load() }
    ToolBar {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ArtField(draft, { draft = it }, stringResource(R.string.query_hint), Modifier.weight(1f), imeAction = ImeAction.Search, onSubmit = search)
            SealButton(stringResource(R.string.look_up), onClick = search)
        }
        if (styles.isReady) SealPills(styles.items, { it }, { it in store.categories }, brush = true, onTap = store::toggle)
    }
}

@Composable
private fun CharacterList(modifier: Modifier, bottomPadding: Dp, titleEndInset: Dp) {
    val store = LocalApp.current.characters
    val router = LocalApp.current.router
    val state = rememberLazyGridState()
    // 換了文字就回到最上方；切換分頁回來時不動
    var shownQuery by rememberSaveable { mutableStateOf(store.query) }
    LaunchedEffect(store.query) {
        if (shownQuery != store.query) state.requestScrollToItem(0)
        shownQuery = store.query
    }
    CardGrid(320.dp, modifier, state, spacing = 0.dp, bottomPadding = bottomPadding) {
        fullWidth {
            val selections = store.selections
            PageTitle(
                R.string.dictionary, R.string.dictionary_description,
                if (selections.isEmpty()) null else stringResource(R.string.selected_count, selections.count { it != null }, selections.size),
                titleEndInset,
            )
        }
        when {
            store.characters.isEmpty() -> fullWidth {
                val title = if (store.query.isEmpty()) stringResource(R.string.query_empty) else stringResource(R.string.query_no_han, store.query)
                Prompt(title, R.string.query_description, EXAMPLES, store::search) {
                    ArrowText(stringResource(R.string.to_radicals)) { router.section = DictionarySection.RADICALS }
                    ArrowText(stringResource(R.string.to_poetry)) { router.section = DictionarySection.POETRY }
                }
            }
            !store.isReady -> fullWidth { LoadMessage(store.hasFailed, store::loadGlyphs) }
            else -> itemsIndexed(
                store.characters,
                key = { index, character -> "$index-$character" },
                span = { _, _ -> GridItemSpan(maxLineSpan) },
            ) { index, character -> CharacterRow(index, character) }
        }
    }
}

@Composable
private fun CharacterRow(index: Int, character: String) {
    val palette = LocalPalette.current
    val store = LocalApp.current.characters
    val glyphs = store.glyphsOf(character)
    val selected = store.selections.getOrNull(index)
    Column(
        Modifier.fillMaxWidth().padding(bottom = 1.dp).background(palette.surface).padding(vertical = 14.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            CharacterTile(character, 56.dp)
            Column {
                Text(stringResource(R.string.position, index + 1), style = ArtText.link, color = palette.seal)
                Text(stringResource(R.string.glyph_count, glyphs.size), style = ArtText.caption, color = palette.ink3)
            }
        }
        if (glyphs.isEmpty()) {
            val message = if (store.categories.isEmpty()) R.string.no_glyph else R.string.no_glyph_filtered
            Text(stringResource(message), Modifier.padding(horizontal = 14.dp), style = ArtText.caption, color = palette.ink3)
        } else {
            val state = rememberLazyListState(maxOf(0, glyphs.indexOf(selected)))
            LazyRow(state = state, contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(glyphs) { glyph -> GlyphCard(glyph, glyph == selected) { store.select(index, glyph) } }
            }
        }
    }
}

@Composable
private fun GlyphCard(glyph: Glyph, isSelected: Boolean, onSelect: () -> Unit) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.size(116.dp, 146.dp)
            .background(palette.surface, shape)
            .border(if (isSelected) 2.dp else 1.dp, if (isSelected) palette.seal else palette.hairline, shape)
            .clickable(onClick = onSelect)
            .clearAndSetSemantics {
                contentDescription = glyph.label
                selected = isSelected
                onClick { onSelect(); true }
            }
            .padding(6.dp),
    ) {
        Box {
            GlyphTile(glyph, Modifier.size(104.dp))
            if (isSelected) {
                Icon(
                    painterResource(R.drawable.ic_check), null,
                    Modifier.align(Alignment.TopEnd).padding(4.dp).background(palette.seal, CircleShape).size(22.dp).padding(4.dp),
                    palette.onSeal,
                )
            }
        }
        Box(Modifier.weight(1f).padding(horizontal = 4.dp), Alignment.CenterStart) {
            Text(glyph.fontName, style = fixedBrush(14.dp), maxLines = 1)
        }
    }
}

/** 收合時貼在右側的把手。 */
@Composable
private fun GridHandle(modifier: Modifier, onOpen: () -> Unit) {
    val palette = LocalPalette.current
    val label = stringResource(R.string.open_grid)
    Surface(
        onOpen, modifier.padding(end = 6.dp).semantics { contentDescription = label },
        shape = CircleShape, color = palette.surface, shadowElevation = 4.dp,
    ) {
        Box(Modifier.width(40.dp).height(96.dp), Alignment.Center) {
            Text(stringResource(R.string.grid_vertical), Modifier.clearAndSetSemantics {}, style = fixedBrush(14.dp))
        }
    }
}
