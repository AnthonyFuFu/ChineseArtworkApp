package com.anthonyfu.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 畫面左右的留白；所有頁面、工具列與橫幅都用這個值，左右緣才會對齊。 */
val Gutter = 16.dp

/** 各頁共用的直向清單：依寬度自動並排卡片，底部讓出客服按鈕。 */
@Composable
fun CardGrid(
    minWidth: Dp,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    spacing: Dp = 16.dp,
    bottomPadding: Dp = 88.dp,
    cells: GridCells = GridCells.Adaptive(minWidth),
    content: LazyGridScope.() -> Unit,
) {
    HideKeyboardOnDrag(state.interactionSource)
    LazyVerticalGrid(
        cells, modifier, state,
        PaddingValues(start = Gutter, end = Gutter, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** 佔滿整列的項目。 */
fun LazyGridScope.fullWidth(key: Any? = null, content: @Composable () -> Unit) =
    item(key, { GridItemSpan(maxLineSpan) }) { content() }
