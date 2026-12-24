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
        PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** 佔滿整列的項目。 */
fun LazyGridScope.fullWidth(key: Any? = null, content: @Composable () -> Unit) =
    item(key, { GridItemSpan(maxLineSpan) }) { content() }
