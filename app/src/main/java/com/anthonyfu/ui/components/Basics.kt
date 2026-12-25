package com.anthonyfu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.anthonyfu.R
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.fixedBrush
import com.anthonyfu.ui.theme.sealBackground

val CardShape = RoundedCornerShape(22.dp)

/** 紙卡；有 onClick 時整張可點。 */
@Composable
fun ArtCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val palette = LocalPalette.current
    val border = BorderStroke(1.dp, palette.hairline)
    if (onClick == null) {
        Surface(modifier, CardShape, palette.surface, palette.ink, border = border, content = content)
    } else {
        Surface(onClick, modifier, shape = CardShape, color = palette.surface, contentColor = palette.ink, border = border, content = content)
    }
}

/** 「藝」字印章。 */
@Composable
fun SealMark(size: Dp) {
    val palette = LocalPalette.current
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).sealBackground(palette).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.seal_mark), style = fixedBrush(size * 0.55f), color = palette.onSeal)
    }
}

@Composable
fun SealButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick, modifier.heightIn(min = 44.dp),
        colors = ButtonDefaults.buttonColors(LocalPalette.current.seal, LocalPalette.current.onSeal),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** 圖示按鈕，點擊範圍 48dp。 */
@Composable
fun IconAction(icon: Int, label: String, tint: Color = LocalPalette.current.ink2, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(icon), label, tint = tint) }
}

/** 膠囊形輸入框。 */
@Composable
fun ArtField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    icon: Int? = null,
    imeAction: ImeAction = ImeAction.Done,
    onSubmit: () -> Unit,
) {
    val palette = LocalPalette.current
    BasicTextField(
        value, onValueChange,
        modifier.semantics { contentDescription = hint },
        textStyle = ArtText.body.copy(color = palette.ink, fontSize = 16.sp),
        singleLine = true,
        cursorBrush = SolidColor(palette.seal),
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = KeyboardActions { onSubmit() },
    ) { field ->
        Row(
            Modifier.background(palette.surfaceSunken, CircleShape).heightIn(min = 46.dp).padding(horizontal = 16.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(painterResource(icon), null, tint = palette.ink2)
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(hint, Modifier.clearAndSetSemantics {}, fontSize = 16.sp, color = palette.ink3, maxLines = 1)
                field()
            }
        }
    }
}

/** 頁面上方固定的工具列底板。 */
@Composable
fun ToolBar(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val palette = LocalPalette.current
    Column(
        modifier.padding(horizontal = Gutter).padding(bottom = 4.dp).fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(28.dp))
            .border(1.dp, palette.hairline, RoundedCornerShape(28.dp))
            .padding(8.dp),
        Arrangement.spacedBy(4.dp),
    ) { content() }
}

/** 區塊標題。 */
@Composable
fun SectionHead(eyebrow: String, title: String) {
    val palette = LocalPalette.current
    Column(Modifier.padding(top = 24.dp), Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.eyebrow, eyebrow), Modifier.clearAndSetSemantics {},
            style = ArtText.caption, fontWeight = FontWeight.Bold, letterSpacing = 0.1.em, color = palette.seal,
        )
        Text(title, Modifier.semantics { heading() }, style = ArtText.brush, fontSize = 22.sp)
    }
}

/** 工具頁的大標題。 */
@Composable
fun PageTitle(title: Int, description: Int, trailing: String? = null, endInset: Dp = 0.dp) {
    val palette = LocalPalette.current
    Row(Modifier.padding(top = 12.dp, end = endInset, bottom = 12.dp), Arrangement.spacedBy(16.dp), Alignment.Bottom) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Text(stringResource(title), Modifier.semantics { heading() }, style = ArtText.title)
            Text(stringResource(description), style = ArtText.caption, color = palette.ink3)
        }
        if (trailing != null) Text(trailing, style = ArtText.caption, color = palette.ink3)
    }
}

/** 帶箭頭的文字；onClick 為 null 時只是外層卡片的提示。 */
@Composable
fun ArrowText(text: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val clickable = if (onClick == null) modifier else modifier.clickable(onClick = onClick).padding(vertical = 13.dp)
    Text(stringResource(R.string.arrow, text), clickable, style = ArtText.link, color = LocalPalette.current.seal)
}

/** 開始拖曳清單時收起鍵盤。 */
@Composable
fun HideKeyboardOnDrag(source: InteractionSource) {
    val focus = LocalFocusManager.current
    val isDragged by source.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) focus.clearFocus() }
}
