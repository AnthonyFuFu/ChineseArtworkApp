package com.anthonyfu.ui.dictionary

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.anthonyfu.data.DictionarySection
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.SegmentedChoice
import com.anthonyfu.ui.theme.LocalApp

/** 字典分頁：上方切換字典、部首、詩詞、春聯、雅稱，各自保留捲動位置。 */
@Composable
fun DictionaryScreen(onAccount: () -> Unit) {
    val router = LocalApp.current.router
    val screens = rememberSaveableStateHolder()
    Column {
        SegmentedChoice(
            DictionarySection.entries, { it.label }, router.section,
            Modifier.padding(start = Gutter, end = Gutter, bottom = 8.dp),
        ) { router.section = it }
        screens.SaveableStateProvider(router.section) {
            when (router.section) {
                DictionarySection.CHARACTERS -> CharactersScreen(onAccount)
                DictionarySection.RADICALS -> RadicalsScreen()
                DictionarySection.POETRY -> PoetryScreen()
                DictionarySection.COUPLETS -> CoupletScreen()
                DictionarySection.ALIASES -> AliasScreen()
            }
        }
    }
}
