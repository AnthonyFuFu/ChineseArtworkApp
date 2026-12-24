package com.anthonyfu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.CellRatio
import com.anthonyfu.model.GridSettings
import com.anthonyfu.model.GuideStyle
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalPalette
import kotlinx.coroutines.delay

/** 集字格的調整項目；字典的面板與帳號設定共用。 */
@Composable
fun GridControls(settings: GridSettings, modifier: Modifier = Modifier, onChange: (GridSettings) -> Unit) {
    Column(modifier, Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberStepper(R.string.columns, settings.columns, GridSettings.COLUMN_RANGE, Modifier.weight(1f)) {
                onChange(settings.copy(columns = it))
            }
            NumberStepper(R.string.rows, settings.rows, GridSettings.ROW_RANGE, Modifier.weight(1f)) {
                onChange(settings.withRows(it))
            }
            NumberStepper(R.string.empty_rows, settings.emptyRows, 0..settings.rows, Modifier.weight(1f)) {
                onChange(settings.copy(emptyRows = it))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Labeled(R.string.guide, Modifier.weight(1f)) {
                SegmentedChoice(GuideStyle.entries, { it.label }, settings.guide) { onChange(settings.copy(guide = it)) }
            }
            Labeled(R.string.ratio, Modifier.weight(1f)) {
                SegmentedChoice(CellRatio.entries, { it.label }, settings.ratio) { onChange(settings.copy(ratio = it)) }
            }
        }
    }
}

@Composable
private fun Labeled(label: Int, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier, Arrangement.spacedBy(4.dp)) {
        Text(stringResource(label), style = ArtText.caption, color = LocalPalette.current.ink3)
        content()
    }
}

/** 加減數字；按住可連續增減。 */
@Composable
private fun NumberStepper(label: Int, value: Int, range: IntRange, modifier: Modifier, onChange: (Int) -> Unit) {
    val name = stringResource(label)
    Labeled(label, modifier) {
        Row(
            Modifier.fillMaxWidth().background(LocalPalette.current.surfaceSunken, CircleShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(R.drawable.ic_minus, stringResource(R.string.decrease, name), value > range.first) { onChange(value - 1) }
            Text("$value", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            StepButton(R.drawable.ic_plus, stringResource(R.string.increase, name), value < range.last) { onChange(value + 1) }
        }
    }
}

@Composable
private fun StepButton(icon: Int, label: String, enabled: Boolean, onStep: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val step by rememberUpdatedState(onStep)
    LaunchedEffect(isPressed, enabled) {
        if (!isPressed || !enabled) return@LaunchedEffect
        delay(400)
        while (true) {
            step()
            delay(80)
        }
    }
    Box(
        Modifier.size(40.dp, 44.dp).alpha(if (enabled) 1f else 0.35f)
            .clickable(source, ripple(bounded = false, radius = 20.dp), enabled, onClick = onStep),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), label, tint = LocalPalette.current.ink2)
    }
}
