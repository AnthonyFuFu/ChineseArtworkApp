package com.anthonyfu.ui.dictionary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.data.CharacterStore
import com.anthonyfu.data.DictionarySection
import com.anthonyfu.model.Glyph
import com.anthonyfu.model.PaperLayout
import com.anthonyfu.model.SignatureLines
import com.anthonyfu.model.SignatureText
import com.anthonyfu.ui.components.ArrowText
import com.anthonyfu.ui.components.ArtField
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.CharacterTile
import com.anthonyfu.ui.components.GlyphTile
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.LoadMessage
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.components.Prompt
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.components.SealPills
import com.anthonyfu.ui.components.SegmentedChoice
import com.anthonyfu.ui.components.ToolBar
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.fixedBrush

private val EXAMPLES = listOf("永字八法", "天地玄黃", "上善若水")

/** 書法字典：輸入一句話，為每個字挑字形，排進集字格或春聯。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharactersScreen(onAccount: () -> Unit) {
    val app = LocalApp.current
    val router = app.router
    val focus = LocalFocusManager.current
    BackHandler(router.isGridShowing) { router.isGridOpen = false }

    val settings = router.adjustedGrid ?: app.preferences.gridDefaults
    val layout = remember(settings) { PaperLayout.of(settings) }
    val isSigning = settings.hasSignature && router.isSigning
    val store = if (isSigning) app.signature else app.characters
    val signatureLengths = SignatureText.lengths(app.signature.query, settings)
    val positions = (if (isSigning) layout.placeSignature(signatureLengths) else layout.cells).map { it?.label }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp // 夠寬就停靠在右側，和字形並排
        val isCovered = router.isGridOpen && !isWide
        val panel = @Composable { modifier: Modifier ->
            GridPanel(
                layout, app.characters.selections, app.signature.selections, signatureLengths, settings, modifier,
                onChange = {
                    if (it.signature && !settings.signature) router.isSigning = true // 剛開啟，接著就要輸入落款
                    router.adjustedGrid = it
                },
                onSign = {
                    router.isSigning = true
                    if (!isWide) router.isGridOpen = false
                },
                onFindCouplet = {
                    router.isGridOpen = false
                    router.section = DictionarySection.COUPLETS
                },
                onAccount = onAccount,
            ) { router.isGridOpen = false }
        }
        Row {
            Box(Modifier.weight(1f).then(if (isCovered) Modifier.clearAndSetSemantics {} else Modifier)) {
                Column {
                    SearchBar(store, isSigning, settings.hasSignature, if (isSigning) settings.signatureLines else SignatureLines.ONE)
                    key(store) { CharacterList(store, isSigning, positions, Modifier.weight(1f)) }
                }
                if (!router.isGridOpen && !WindowInsets.isImeVisible) { // 打字時收起，小手機上才不會蓋住輸入框
                    GridBar(
                        settings.paper, app.characters.selections + if (settings.hasSignature) app.signature.selections else emptyList(),
                        layout.cells.size + layout.signature.sumOf { it.size },
                        Modifier.align(Alignment.BottomCenter).padding(Gutter),
                    ) {
                        focus.clearFocus()
                        router.isGridOpen = true
                    }
                }
            }
            if (router.isGridOpen && isWide) panel(Modifier.width(340.dp).fillMaxHeight())
        }
        if (isCovered) panel(Modifier.fillMaxSize())
    }
}

@Composable
private fun SearchBar(store: CharacterStore, isSigning: Boolean, hasSignature: Boolean, lines: SignatureLines) {
    val router = LocalApp.current.router
    val styles = LocalApp.current.content.scriptStyles
    val focus = LocalFocusManager.current
    /** 每個輸入框的文字；落款有兩行時各有一個。 */
    fun read(): List<String> {
        if (!isSigning) return listOf(store.query)
        val split = SignatureText.split(store.query)
        return if (lines == SignatureLines.TWO) split else listOf(split.joinToString(""))
    }
    // 按下「查字」才送出，輸入法選字途中不會一直換結果
    var drafts by rememberSaveable(store, lines) { mutableStateOf(read()) }
    // 部首、詩詞或春聯帶來新的文字時跟著更新
    var shownQuery by rememberSaveable(store) { mutableStateOf(store.query) }
    LaunchedEffect(store, store.query) {
        if (shownQuery != store.query) drafts = read()
        shownQuery = store.query
    }
    val search = {
        store.search(if (isSigning) SignatureText.join(drafts) else drafts.first())
        focus.clearFocus()
    }
    LaunchedEffect(store.isReady) { styles.load() }
    ToolBar {
        if (hasSignature) {
            SegmentedChoice(listOf(false, true), { if (it) "落款" else "正文" }, isSigning, Modifier.widthIn(max = 420.dp)) { router.isSigning = it }
        }
        drafts.forEachIndexed { index, draft ->
            val hint = when {
                !isSigning -> R.string.query_hint
                drafts.size == 1 -> R.string.signature_hint
                index == 0 -> R.string.signature_first_line
                else -> R.string.signature_second_line
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ArtField(
                    draft, { text -> drafts = drafts.mapIndexed { i, old -> if (i == index) text else old } }, stringResource(hint),
                    Modifier.weight(1f), imeAction = ImeAction.Search, onSubmit = search,
                )
                if (index == drafts.lastIndex) SealButton(stringResource(R.string.look_up), onClick = search)
            }
        }
        if (styles.isReady) SealPills(styles.items, { it }, { it in store.categories }, brush = true, onTap = store::toggle)
    }
}

@Composable
private fun CharacterList(store: CharacterStore, isSigning: Boolean, positions: List<String?>, modifier: Modifier) {
    val router = LocalApp.current.router
    val state = rememberLazyGridState()
    // 換了文字就回到最上方；切換分頁回來時不動
    var shownQuery by rememberSaveable { mutableStateOf(store.query) }
    LaunchedEffect(store.query) {
        if (shownQuery != store.query) state.requestScrollToItem(0)
        shownQuery = store.query
    }
    CardGrid(320.dp, modifier, state, spacing = 0.dp, bottomPadding = 88.dp) { // 讓出集字格列
        fullWidth {
            val selections = store.selections
            PageTitle(
                R.string.dictionary, R.string.dictionary_description,
                if (selections.isEmpty()) null else stringResource(R.string.selected_count, selections.count { it != null }, selections.size),
            )
        }
        when {
            isSigning && store.query.isEmpty() -> fullWidth {
                Prompt(stringResource(R.string.signature_empty), R.string.signature_description, emptyList(), store::search) {
                    ArrowText(stringResource(R.string.to_aliases)) { router.section = DictionarySection.ALIASES }
                }
            }
            store.characters.isEmpty() -> fullWidth {
                val title = if (store.query.isEmpty()) stringResource(R.string.query_empty) else stringResource(R.string.query_no_han, store.query)
                Prompt(title, R.string.query_description, EXAMPLES, store::search) {
                    ArrowText(stringResource(R.string.to_radicals)) { router.section = DictionarySection.RADICALS }
                    ArrowText(stringResource(R.string.to_poetry)) { router.section = DictionarySection.POETRY }
                    ArrowText(stringResource(R.string.to_couplets)) { router.section = DictionarySection.COUPLETS }
                }
            }
            !store.isReady -> fullWidth { LoadMessage(store.failure, store::loadGlyphs) }
            else -> itemsIndexed(
                store.characters,
                key = { index, character -> "$index-$character" },
                span = { _, _ -> GridItemSpan(maxLineSpan) },
            ) { index, character -> CharacterRow(store, index, character, positions.getOrNull(index)) }
        }
    }
}

@Composable
private fun CharacterRow(store: CharacterStore, index: Int, character: String, position: String?) {
    val palette = LocalPalette.current
    val glyphs = store.glyphsOf(character)
    val selected = store.selections.getOrNull(index)
    Column(
        Modifier.fillMaxWidth().padding(bottom = 1.dp).background(palette.surface).padding(vertical = 14.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            CharacterTile(character, 56.dp)
            Column {
                Text(position ?: stringResource(R.string.no_room), style = ArtText.link, color = palette.seal)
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
