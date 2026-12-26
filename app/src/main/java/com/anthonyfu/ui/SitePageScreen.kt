package com.anthonyfu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.anthonyfu.model.SitePage
import com.anthonyfu.ui.components.ArrowText
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalPalette

/** 說明頁：關於、聯繫、隱私與條款共用。標題已在上方工具列，內文從導言開始。 */
@Composable
fun SitePageScreen(page: SitePage, onFeedback: () -> Unit) {
    val palette = LocalPalette.current
    val browser = LocalUriHandler.current
    SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
        Column(
            // 平板上限制行寬並置中，方便閱讀
            Modifier.fillMaxWidth().wrapContentWidth().widthIn(max = 720.dp).fillMaxWidth()
                .padding(start = Gutter, end = Gutter, top = 12.dp, bottom = 40.dp),
            Arrangement.spacedBy(28.dp),
        ) {
            Text(page.lead, color = palette.ink2, fontSize = 17.sp, lineHeight = 1.75.em)
            HorizontalDivider(color = palette.hairline)
            for (section in page.sections) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(section.heading, Modifier.semantics { heading() }, style = ArtText.brush, fontSize = 20.sp)
                    for (paragraph in section.paragraphs) {
                        Text(paragraph, color = palette.ink2, fontSize = 16.sp, lineHeight = 1.75.em)
                    }
                    for (link in section.links) ArrowText(link.label) { if (link.url == "feedback") onFeedback() else browser.openUri(link.url) }
                }
            }
        }
    }
}
