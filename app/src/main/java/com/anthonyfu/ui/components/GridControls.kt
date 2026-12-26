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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.model.BannerLength
import com.anthonyfu.model.CellRatio
import com.anthonyfu.model.CoupletKind
import com.anthonyfu.model.GridSettings
import com.anthonyfu.model.GuideStyle
import com.anthonyfu.model.PaperKind
import com.anthonyfu.model.SignatureLines
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalPalette
import kotlinx.coroutines.delay

/** 集字格與春聯的調整項目；字典的面板與帳號設定共用。 */
@Composable
fun GridControls(settings: GridSettings, modifier: Modifier = Modifier, onChange: (GridSettings) -> Unit) {
    Column(modifier, Arrangement.spacedBy(8.dp)) {
        when (settings.paper) {
            PaperKind.GRID -> PoemControls(settings, onChange)
            PaperKind.COUPLET -> CoupletControls(settings, onChange)
        }
    }
}

@Composable
private fun PoemControls(settings: GridSettings, onChange: (GridSettings) -> Unit) {
    NumberStepper(R.string.columns, settings.columns, GridSettings.COLUMN_RANGE) { onChange(settings.copy(columns = it)) }
    NumberStepper(R.string.rows, settings.rows, GridSettings.ROW_RANGE) { onChange(settings.withRows(it)) }
    NumberStepper(R.string.empty_rows, settings.emptyRows, 0..settings.rows) { onChange(settings.copy(emptyRows = it)) }
    Labeled(R.string.guide) {
        SegmentedChoice(GuideStyle.entries, { it.label }, settings.guide) { onChange(settings.copy(guide = it)) }
    }
    if (settings.guide == GuideStyle.NONE) {
        Toggle(R.string.center_line, settings.showsCenterLine) { onChange(settings.copy(showsCenterLine = it)) }
    }
    Labeled(R.string.ratio) {
        SegmentedChoice(CellRatio.entries, { it.label }, settings.ratio) { onChange(settings.copy(ratio = it)) }
    }
    Toggle(R.string.signature, settings.signature) { onChange(settings.withSignature(it)) }
    if (settings.signature) {
        Labeled(R.string.signature_lines) {
            SegmentedChoice(SignatureLines.entries, { it.label }, settings.signatureLines) { onChange(settings.copy(signatureLines = it)) }
        }
        Toggle(R.string.signature_center_line, settings.showsSignatureLine) { onChange(settings.copy(showsSignatureLine = it)) }
    }
    Toggle(R.string.seals, settings.stampsSeals) { onChange(settings.copy(stampsSeals = it)) }
}

@Composable
private fun CoupletControls(settings: GridSettings, onChange: (GridSettings) -> Unit) {
    Labeled(R.string.couplet) {
        SegmentedChoice(CoupletKind.entries, { it.label }, settings.couplet) { onChange(settings.copy(couplet = it)) }
    }
    val hint = when (settings.couplet) {
        CoupletKind.TRIPLE -> {
            Labeled(R.string.banner) {
                SegmentedChoice(BannerLength.entries, { it.label }, settings.banner) { onChange(settings.copy(banner = it)) }
            }
            R.string.couplet_hint_triple
        }
        CoupletKind.PAIR -> R.string.couplet_hint_pair
        CoupletKind.FOUR -> {
            NumberStepper(R.string.strips, settings.strips, GridSettings.STRIP_RANGE) { onChange(settings.copy(strips = it)) }
            R.string.couplet_hint_four
        }
    }
    Text(stringResource(hint), style = ArtText.caption, color = LocalPalette.current.ink3)
}

@Composable
private fun Toggle(label: Int, isOn: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().toggleable(isOn, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = ArtText.body, color = palette.ink2)
        Switch(isOn, null, colors = SwitchDefaults.colors(palette.onSeal, palette.seal))
    }
}

/** 名稱在左、控制項在右；系統字級很大時改成上下排列。 */
@Composable
private fun Labeled(label: Int, content: @Composable () -> Unit) {
    val name = @Composable { Text(stringResource(label), Modifier.widthIn(min = 60.dp), style = ArtText.body, color = LocalPalette.current.ink2) }
    if (LocalDensity.current.fontScale > 1.4f) {
        Column {
            name()
            content()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            name()
            content()
        }
    }
}

/** 加減數字；按住可連續增減。 */
@Composable
private fun NumberStepper(label: Int, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    val name = stringResource(label)
    Labeled(label) {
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
        Modifier.size(48.dp, 44.dp).alpha(if (enabled) 1f else 0.35f)
            .clickable(source, ripple(bounded = false, radius = 20.dp), enabled, onClick = onStep),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), label, tint = LocalPalette.current.ink2)
    }
}
