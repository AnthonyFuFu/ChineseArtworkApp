package com.anthonyfu.ui.dictionary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.anthonyfu.R
import com.anthonyfu.data.ApiClient
import com.anthonyfu.model.Glyph
import com.anthonyfu.model.GridSettings
import com.anthonyfu.model.PaperKind
import com.anthonyfu.model.PaperLayout
import com.anthonyfu.model.SealKind
import com.anthonyfu.model.SignatureLines
import com.anthonyfu.ui.components.ArrowText
import com.anthonyfu.ui.components.GlyphTile
import com.anthonyfu.ui.components.GridControls
import com.anthonyfu.ui.components.IconAction
import com.anthonyfu.ui.components.LimitedFontScale
import com.anthonyfu.ui.components.SegmentedChoice
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette

/** 集字格與春聯。平時只佔底部一條（GridBar），不擋住字形；點開才看整張。 */
@Composable
fun GridPanel(
    layout: PaperLayout, glyphs: List<Glyph?>, signature: List<Glyph?>, signatureLengths: List<Int>, settings: GridSettings, modifier: Modifier,
    onChange: (GridSettings) -> Unit, onSign: () -> Unit, onFindCouplet: () -> Unit, onAccount: () -> Unit, onClose: () -> Unit,
) {
    val palette = LocalPalette.current
    val member = LocalApp.current.account.member
    val available = SealKind.entries.filter { member?.seals?.get(it) != null }.toSet()
    val places = layout.placeSeals(settings, available, signatureLengths)
    val seals = places.mapNotNull { place -> ApiClient.imageUrl(member?.seals?.get(place.kind))?.let { SealImage(place, it) } }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var showsControls by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(
        modifier.background(palette.surface)
            .pointerInput(Unit) {} // 不讓觸控穿到底下的清單
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
    ) {
        val isSideBySide = maxWidth >= 560.dp && maxHeight < 420.dp // 又寬又矮（手機橫放）
        val controlsLimit = maxHeight * if (maxHeight < 420.dp) 0.42f else 0.5f // 小手機多留一點給紙張，設定可捲動
        val paper = @Composable { paperModifier: Modifier ->
            PaperCanvas(layout, glyphs, signature, signatureLengths, seals, settings, zoom, { zoom = it }, paperModifier.clip(RoundedCornerShape(16.dp)))
        }
        val controls = @Composable {
            PanelTools(showsControls, { showsControls = !showsControls }, zoom) { zoom = it.coerceIn(ZOOM_RANGE) }
            if (showsControls) {
                GridControls(settings, Modifier.padding(top = 6.dp), onChange)
                if (settings.paper == PaperKind.COUPLET) ArrowText(stringResource(R.string.find_couplet), onClick = onFindCouplet)
                if (settings.hasSignature) ArrowText(stringResource(R.string.write_signature), onClick = onSign)
                if (settings.paper == PaperKind.GRID && settings.stampsSeals && available.isEmpty()) {
                    ArrowText(stringResource(if (member == null) R.string.log_in_for_seals else R.string.upload_seals), onClick = onAccount)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                SegmentedChoice(PaperKind.entries, { it.label }, settings.paper, Modifier.weight(1f, fill = false).widthIn(max = 420.dp)) {
                    onChange(settings.copy(paper = it))
                    zoom = 1f
                    showsControls = true
                }
                IconAction(R.drawable.ic_close, stringResource(R.string.close_grid), onClick = onClose)
            }
            val overflow = glyphs.size - layout.cells.size
            if (overflow > 0) {
                val message = if (settings.paper == PaperKind.GRID) R.string.grid_overflow else R.string.couplet_overflow
                Text(stringResource(message, overflow), style = ArtText.caption, color = palette.seal)
            }
            val unsigned = signatureLengths.mapIndexed { line, length -> length - layout.signature.getOrNull(line).orEmpty().size }
            unsigned.forEachIndexed { line, count ->
                val message = when {
                    settings.signatureLines == SignatureLines.ONE -> R.string.signature_overflow_one
                    line == 0 -> R.string.signature_overflow_first
                    else -> R.string.signature_overflow_second
                }
                if (count > 0) Text(stringResource(message, count), style = ArtText.caption, color = palette.seal)
            }
            val hasRoom = setOf(SealKind.STUDIO, SealKind.NAME).intersect(available).all { kind -> places.any { it.kind == kind } }
            if (settings.hasSignature && settings.stampsSeals && unsigned.all { it <= 0 } && !hasRoom) {
                Text(stringResource(R.string.seal_overflow), style = ArtText.caption, color = palette.seal)
            }
            if (isSideBySide) {
                Row(Modifier.weight(1f), Arrangement.spacedBy(16.dp)) {
                    paper(Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.weight(0.8f).verticalScroll(rememberScrollState())) { controls() }
                }
            } else {
                paper(Modifier.weight(1f).fillMaxWidth())
                Column(Modifier.heightIn(max = controlsLimit).verticalScroll(rememberScrollState())) { controls() }
            }
        }
    }
}

/** 展開設定與縮放。 */
@Composable
private fun PanelTools(showsControls: Boolean, onToggle: () -> Unit, zoom: Float, onZoom: (Float) -> Unit) {
    val palette = LocalPalette.current
    val color = if (showsControls) palette.seal else palette.ink2
    LimitedFontScale {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.clip(CircleShape).background(if (showsControls) palette.surfaceSunken else palette.surface)
                    .clickable(onClick = onToggle).heightIn(min = 44.dp).padding(horizontal = 14.dp),
                Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_tune), null, Modifier.size(20.dp), color)
                Text(stringResource(R.string.grid_options), style = ArtText.link, color = color, maxLines = 1)
            }
            Spacer(Modifier.weight(1f))
            IconAction(R.drawable.ic_minus, stringResource(R.string.zoom_out)) { onZoom(zoom * 0.8f) }
            Text(
                stringResource(R.string.zoom_fit),
                Modifier.clip(CircleShape).clickable(zoom != 1f) { onZoom(1f) }.alpha(if (zoom == 1f) 0.4f else 1f).padding(8.dp, 12.dp),
                style = ArtText.link, color = palette.ink2, maxLines = 1,
            )
            IconAction(R.drawable.ic_plus, stringResource(R.string.zoom_in)) { onZoom(zoom * 1.25f) }
        }
    }
}

/** 收合時的一條：看得到最近選的字與進度，點一下看整張。 */
@Composable
fun GridBar(paper: PaperKind, glyphs: List<Glyph?>, capacity: Int, modifier: Modifier, onOpen: () -> Unit) {
    val palette = LocalPalette.current
    val filled = glyphs.filterNotNull()
    val label = stringResource(R.string.open_grid, paper.label)
    Surface(
        onOpen, modifier.widthIn(max = 480.dp).fillMaxWidth().semantics { contentDescription = label },
        shape = CircleShape, color = palette.surface, shadowElevation = 6.dp,
    ) {
        LimitedFontScale {
            Row(
                Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp).clearAndSetSemantics {},
                Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_grid), null, Modifier.size(20.dp), palette.seal)
                Text(paper.label, style = ArtText.brush, color = palette.ink, maxLines = 1)
                // 最近幾個字；放得下幾個就顯示幾個
                BoxWithConstraints(Modifier.weight(1f), Alignment.CenterEnd) {
                    val count = (maxWidth / 40.dp).toInt()
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (glyph in filled.takeLast(count)) GlyphTile(glyph, Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)))
                    }
                }
                Text("${filled.size} / $capacity", style = ArtText.caption, color = palette.ink3, maxLines = 1)
                Icon(painterResource(R.drawable.ic_expand), null, Modifier.size(20.dp), palette.seal)
            }
        }
    }
}
