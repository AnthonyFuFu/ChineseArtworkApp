package com.anthonyfu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.model.GridSettings
import com.anthonyfu.ui.components.ArtCard
import com.anthonyfu.ui.components.Avatar
import com.anthonyfu.ui.components.GridControls
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.PageTitle
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.Tone
import com.anthonyfu.ui.theme.fixedBrush
import com.anthonyfu.ui.theme.heroBackground
import com.anthonyfu.ui.theme.sealBackground

/** 設定：色調、集字格預設值，以及個人資料的入口。 */
@Composable
fun SettingsScreen(onEditProfile: () -> Unit) {
    val palette = LocalPalette.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 32.dp)) {
        PageTitle(R.string.settings, R.string.settings_description)
        ArtCard {
            Column {
                Tones()
                HorizontalDivider(color = palette.hairline)
                GridDefaults()
                HorizontalDivider(color = palette.hairline)
                ProfileLink(onEditProfile)
            }
        }
    }
}

@Composable
private fun BlockTitle(title: Int, description: Int) {
    Text(stringResource(title), Modifier.semantics { heading() }, style = ArtText.brush, fontSize = 20.sp)
    Text(stringResource(description), Modifier.padding(top = 4.dp, bottom = 16.dp), style = ArtText.caption, color = LocalPalette.current.ink3)
}

@Composable
private fun Tones() {
    val preferences = LocalApp.current.preferences
    Column(Modifier.padding(20.dp)) {
        BlockTitle(R.string.tone, R.string.tone_description)
        BoxWithConstraints {
            val columns = maxOf(1, (maxWidth / 140.dp).toInt())
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                for (tones in Tone.entries.chunked(columns)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (tone in tones) ToneChoice(tone, tone == preferences.tone, Modifier.weight(1f)) { preferences.save(tone) }
                        repeat(columns - tones.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** 以該色調畫縮圖，與實際畫面一致。 */
@Composable
private fun ToneChoice(tone: Tone, isSelected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val palette = tone.palette
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.clip(shape).clickable(onClick = onSelect).semantics { selected = isSelected }) {
        Box {
            Column(
                Modifier.height(104.dp).fillMaxWidth().background(palette.paper, shape)
                    .border(if (isSelected) 2.dp else 1.dp, if (isSelected) palette.seal else palette.hairlineStrong, shape).padding(10.dp),
                Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(9.dp)).heroBackground(palette), Alignment.CenterEnd) {
                    Text(
                        stringResource(R.string.seal_mark), Modifier.padding(end = 10.dp).clearAndSetSemantics {},
                        style = fixedBrush(38.dp, FontWeight.Black), color = Color.White.copy(alpha = 0.28f),
                    )
                }
                Row(Modifier.height(22.dp), Arrangement.spacedBy(6.dp)) {
                    repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().background(palette.surface, RoundedCornerShape(6.dp))) }
                    Box(Modifier.width(24.dp).fillMaxHeight().clip(RoundedCornerShape(7.dp)).sealBackground(palette))
                }
            }
            if (isSelected) {
                Icon(
                    painterResource(R.drawable.ic_check), null,
                    Modifier.align(Alignment.TopEnd).padding(8.dp).background(palette.seal, CircleShape).size(22.dp).padding(4.dp),
                    palette.onSeal,
                )
            }
        }
        Text(tone.label, Modifier.padding(start = 4.dp, top = 8.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(tone.pigment, Modifier.padding(start = 4.dp, bottom = 4.dp), style = ArtText.caption, color = LocalPalette.current.ink3)
    }
}

@Composable
private fun GridDefaults() {
    val app = LocalApp.current
    val save = { settings: GridSettings ->
        app.router.adjustedGrid = null // 字典面板改從新的預設值開始
        app.preferences.save(settings)
    }
    Column(Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 8.dp)) {
        BlockTitle(R.string.grid_defaults, R.string.grid_defaults_description)
        GridControls(app.preferences.gridDefaults, onChange = save)
        Text(
            stringResource(R.string.reset), Modifier.padding(top = 8.dp).clickable { save(GridSettings()) }.padding(vertical = 12.dp),
            LocalPalette.current.ink3,
        )
    }
}

@Composable
private fun ProfileLink(onClick: () -> Unit) {
    val palette = LocalPalette.current
    val member = LocalApp.current.account.member
    Row(Modifier.clickable(onClick = onClick).padding(20.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Avatar(member, 52.dp)
        Column(Modifier.weight(1f)) {
            Text(member?.name ?: stringResource(R.string.not_logged_in), style = ArtText.brush, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(member?.email ?: stringResource(R.string.log_in_description), style = ArtText.caption, color = palette.ink3)
        }
        Text(stringResource(if (member == null) R.string.log_in_link else R.string.edit), style = ArtText.link, color = palette.seal)
    }
}
