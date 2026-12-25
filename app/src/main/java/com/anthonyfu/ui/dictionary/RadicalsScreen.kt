package com.anthonyfu.ui.dictionary

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.model.Radical
import com.anthonyfu.model.splitHan
import com.anthonyfu.model.strokeLabel
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.ArtField
import com.anthonyfu.ui.components.CardGrid
import com.anthonyfu.ui.components.CharacterTile
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.LoadOnEnter
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.components.SealButton
import com.anthonyfu.ui.components.SealPills
import com.anthonyfu.ui.components.ToolBar
import com.anthonyfu.ui.components.fullWidth
import com.anthonyfu.ui.components.loadState
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.fixedBrush
import kotlinx.coroutines.launch

private const val DEFAULT_RADICAL = "水"

/** 詳細卡片在清單中的位置，選了部首後捲到這裡。 */
private const val DETAIL_INDEX = 1

/** 部首檢字：選部首、點字，收集好要寫的字再帶到字典。 */
@Composable
fun RadicalsScreen() {
    val palette = LocalPalette.current
    val remote = LocalApp.current.content.radicals
    val radicals = remote.items
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val state = rememberLazyGridState()
    /** 篩選的筆畫數，null 為全部。 */
    var strokes by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedName by rememberSaveable { mutableStateOf(DEFAULT_RADICAL) }
    var lookup by rememberSaveable { mutableStateOf("") }
    var lookupMissed by rememberSaveable { mutableStateOf(false) }
    val selected = radicals.find { it.radical == selectedName }
    val groups = remember(radicals, strokes) {
        radicals.filter { strokes == null || it.strokes == strokes }.groupBy { it.strokes }
    }

    fun select(radical: Radical) {
        selectedName = radical.radical
        // 字表排在部首表上方，捲過去才看得到結果
        scope.launch { state.animateScrollToItem(DETAIL_INDEX) }
    }

    /** 以輸入的最後一個漢字反查；輸入法組字中還沒有漢字，不會誤判為查不到。 */
    fun findRadical(text: String) {
        lookup = text
        val character = splitHan(text).lastOrNull()
        val found = character?.let { radicals.find { radical -> it in radical } }
        lookupMissed = character != null && found == null && remote.isReady
        if (found != null) {
            strokes = null
            select(found)
        } else if (lookupMissed) {
            scope.launch { state.animateScrollToItem(0) } // 提示在最上方
        }
    }

    LoadOnEnter(remote)
    Column {
        ToolBar {
            ArtField(lookup, ::findRadical, stringResource(R.string.lookup_hint), Modifier.fillMaxWidth()) { focus.clearFocus() }
            val all = stringResource(R.string.all)
            SealPills(listOf(null) + radicals.map { it.strokes }.distinct(), { it?.toString() ?: all }, { it == strokes }) { strokes = it }
        }
        CardGrid(54.dp, Modifier.weight(1f), state, spacing = 6.dp, bottomPadding = 16.dp) {
            fullWidth {
                Column {
                    PageTitle(R.string.radicals, R.string.radicals_description)
                    if (lookupMissed) Text(stringResource(R.string.lookup_missed), Modifier.padding(vertical = 4.dp), palette.seal)
                }
            }
            loadState(remote)
            if (selected != null) fullWidth { RadicalDetail(selected) }
            for ((count, items) in groups) {
                fullWidth {
                    Text(strokeLabel(count), Modifier.padding(top = 14.dp).semantics { heading() }, palette.ink3)
                }
                items(items) { RadicalButton(it, it == selected) { select(it) } }
            }
        }
        PickedTray()
    }
}

@Composable
private fun RadicalButton(radical: Radical, isActive: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val color = if (isActive) palette.onSeal else palette.ink
    val label = stringResource(R.string.radical_title, radical.radical)
    Box(
        Modifier.height(56.dp).clip(RoundedCornerShape(12.dp)).background(if (isActive) palette.seal else Color.Transparent)
            .clickable(onClick = onClick).semantics {
                contentDescription = label
                this.selected = isActive
            },
        Alignment.Center,
    ) {
        Text(radical.radical, style = fixedBrush(26.dp), color = color)
        Text(radical.variants, Modifier.align(Alignment.BottomEnd).padding(4.dp), style = fixedBrush(11.dp), color = color.copy(alpha = 0.7f))
    }
}

/** 選到的部首與所屬的字；字很多時在卡片裡自己捲動。 */
@Composable
private fun RadicalDetail(radical: Radical) {
    val palette = LocalPalette.current
    val store = LocalApp.current.characters
    val picked = store.characters.toSet()
    ArtCard(Modifier.fillMaxWidth()) {
        Column {
            Row(Modifier.padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                CharacterTile(radical.radical, 72.dp)
                Column {
                    Text(stringResource(R.string.radical_title, radical.radical), Modifier.semantics { heading() }, style = ArtText.brush, fontSize = 21.sp)
                    Text(stringResource(R.string.radical_info, radical.strokes, radical.count), style = ArtText.caption, color = palette.ink3)
                    if (radical.variants.isNotEmpty()) {
                        Text(stringResource(R.string.radical_variants, radical.variants), style = ArtText.caption, color = palette.ink3)
                    }
                }
            }
            HorizontalDivider(color = palette.hairline)
            key(radical.radical) { // 換部首時回到最上方
                LazyVerticalGrid(GridCells.Adaptive(46.dp), Modifier.height(250.dp), contentPadding = PaddingValues(12.dp, 0.dp, 12.dp, 16.dp)) {
                    if (radical.groups.isEmpty()) {
                        fullWidth { Text(stringResource(R.string.radical_empty), Modifier.padding(4.dp, 24.dp), palette.ink3) }
                    }
                    for (group in radical.groups) {
                        fullWidth { Text(group.label, Modifier.padding(start = 4.dp, top = 12.dp), style = ArtText.caption, color = palette.ink3) }
                        items(group.characters) { character ->
                            val label = stringResource(R.string.add_character, character)
                            Box(
                                Modifier.height(48.dp).clickable { store.append(character) }.semantics { contentDescription = label },
                                Alignment.Center,
                            ) {
                                Text(character, style = fixedBrush(22.dp), color = if (character in picked) palette.seal else palette.ink)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 底部的「要寫的字」，與字典頁共用同一份文字；點一下移除，長按可清空。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PickedTray() {
    val palette = LocalPalette.current
    val store = LocalApp.current.characters
    val router = LocalApp.current.router
    val characters = store.characters
    val state = rememberLazyListState()
    var menuIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(characters.size) { if (characters.isNotEmpty()) state.animateScrollToItem(characters.lastIndex) }

    Row(
        Modifier.padding(start = Gutter, top = 4.dp, end = 84.dp, bottom = 8.dp).fillMaxWidth().heightIn(min = 64.dp)
            .background(palette.surface, CircleShape).border(1.dp, palette.hairline, CircleShape).padding(start = 14.dp, end = 8.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        if (characters.isEmpty()) {
            Text(stringResource(R.string.tray_hint), style = ArtText.caption, color = palette.ink3)
            return@Row
        }
        LazyRow(Modifier.weight(1f), state, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            itemsIndexed(characters) { index, character ->
                val label = stringResource(R.string.remove_character, character)
                Box {
                    Box(
                        Modifier.combinedClickable(onLongClick = { menuIndex = index }) { store.removeAt(index) }
                            .semantics { contentDescription = label },
                    ) { CharacterTile(character, 44.dp) }
                    DropdownMenu(menuIndex == index, { menuIndex = null }) {
                        DropdownMenuItem({ Text(stringResource(R.string.clear)) }, {
                            menuIndex = null
                            store.clear()
                        })
                    }
                }
            }
        }
        SealButton(stringResource(R.string.tray_search, characters.size)) { router.showDictionary() }
    }
}
