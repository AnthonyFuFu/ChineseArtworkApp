package com.anthonyfu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anthonyfu.ui.theme.BrushFont
import com.anthonyfu.ui.theme.LocalPalette

@Composable
private fun Pill(text: String, isActive: Boolean, activeColor: Color, textColor: Color, brush: Boolean, padding: Dp, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(CircleShape)
            .background(if (isActive) activeColor else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = isActive }
            .defaultMinSize(40.dp, 40.dp)
            .padding(horizontal = padding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, color = if (isActive) textColor else LocalPalette.current.ink2, maxLines = 1,
            fontSize = if (brush) 16.sp else 14.sp,
            fontFamily = if (brush) BrushFont else null,
            fontWeight = if (brush) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/** 橫向空間固定的地方，系統字級最多放大到 1.3 倍，字才不會超出外框。 */
@Composable
fun LimitedFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f)), content)
}

/** 平均分滿整列的單選，例如 十字格／九宮格。 */
@Composable
fun <T> SegmentedChoice(options: List<T>, label: (T) -> String, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    val palette = LocalPalette.current
    LimitedFontScale {
        Row(modifier.fillMaxWidth().background(palette.surfaceSunken, CircleShape).padding(3.dp)) {
            for (option in options) {
                Pill(label(option), option == selected, palette.surface, palette.seal, false, 4.dp, Modifier.weight(1f)) { onSelect(option) }
            }
        }
    }
}

/** 內容頁的篩選，底色為紙。 */
@Composable
fun <T> FilterTabs(options: List<T>, label: (T) -> String, selected: T, onSelect: (T) -> Unit) {
    val palette = LocalPalette.current
    Box { // 底色只有選項的寬度，不佔滿整列
        Row(Modifier.clip(CircleShape).background(palette.surfaceSunken).horizontalScroll(rememberScrollState()).padding(3.dp)) {
            for (option in options) {
                Pill(label(option), option == selected, palette.surface, palette.ink, false, 13.dp, Modifier) { onSelect(option) }
            }
        }
    }
}

/** 工具列裡可橫向捲動的選項，選到的以印色標示。 */
@Composable
fun <T> SealPills(options: List<T>, label: (T) -> String, isActive: (T) -> Boolean, brush: Boolean = false, onTap: (T) -> Unit) {
    val palette = LocalPalette.current
    val state = rememberLazyListState()
    val active = options.indexOfFirst(isActive)
    // 選到的項目不在畫面內時捲過去
    LaunchedEffect(active, options.size) {
        val layout = state.layoutInfo
        val item = layout.visibleItemsInfo.find { it.index == active }
        val isVisible = item != null && item.offset >= 0 && item.offset + item.size <= layout.viewportEndOffset
        if (active >= 0 && !isVisible) state.animateScrollToItem(maxOf(0, active - 2))
    }
    LazyRow(state = state) {
        items(options.size) {
            Pill(label(options[it]), isActive(options[it]), palette.seal, palette.onSeal, brush, 13.dp, Modifier) { onTap(options[it]) }
        }
    }
}
