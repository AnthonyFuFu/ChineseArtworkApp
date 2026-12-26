package com.anthonyfu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.anthonyfu.R
import com.anthonyfu.data.AppTab
import com.anthonyfu.model.Article
import com.anthonyfu.model.SitePage
import com.anthonyfu.ui.components.Avatar
import com.anthonyfu.ui.components.Gutter
import com.anthonyfu.ui.components.IconAction
import com.anthonyfu.ui.components.LimitedFontScale
import com.anthonyfu.ui.components.BrandMark
import com.anthonyfu.ui.dictionary.DictionaryScreen
import com.anthonyfu.ui.theme.ArtText
import com.anthonyfu.ui.theme.LocalApp
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.paperBackground
import kotlinx.serialization.Serializable

@Serializable
private object MainRoute

@Serializable
private data class ArticleRoute(val id: Int, val collection: ArticleCollection)

@Serializable
private data class SitePageRoute(val id: String)

@Serializable
private object SettingsRoute

@Serializable
private object ProfileRoute

/** 整個 App：分頁主畫面，以及文章、說明頁、設定、登入與個人資料等可推入的頁面。 */
@Composable
fun ArtApp() {
    val navigation = rememberNavController()
    val back: () -> Unit = { navigation.popBackStack() }
    val openArticle = { article: Article, collection: ArticleCollection -> navigation.navigate(ArticleRoute(article.id, collection)) }
    val account = LocalApp.current.account
    // 從 Google 回來時 App 可能是重新開啟的，要回到登入頁
    LaunchedEffect(account.isBackFromGoogle) {
        if (!account.isBackFromGoogle) return@LaunchedEffect
        account.isBackFromGoogle = false
        navigation.navigate(ProfileRoute) { launchSingleTop = true }
    }
    NavHost(navigation, MainRoute) {
        composable<MainRoute> {
            MainScreen(openArticle, { navigation.navigate(SitePageRoute(it.id)) }, { navigation.navigate(ProfileRoute) }, { navigation.navigate(SettingsRoute) })
        }
        composable<ArticleRoute> { entry ->
            val route = entry.toRoute<ArticleRoute>()
            Page(stringResource(route.collection.label), back) {
                ArticleScreen(route.id, route.collection) { openArticle(it, route.collection) }
            }
        }
        composable<SitePageRoute> { entry ->
            val id = entry.toRoute<SitePageRoute>().id
            val page = LocalApp.current.sitePages.first { it.id == id }
            Page(page.title, back) { SitePageScreen(page) }
        }
        composable<SettingsRoute> {
            Page(stringResource(R.string.settings), back) { SettingsScreen { navigation.navigate(ProfileRoute) } }
        }
        composable<ProfileRoute> {
            val isGuest = LocalApp.current.account.run { member == null && !isRestoring }
            Page(stringResource(if (isGuest) R.string.log_in_or_register else R.string.profile_and_seals), back) { ProfileScreen() }
        }
    }
}

/** 帶返回鍵與標題的頁面。 */
@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().paperBackground(LocalPalette.current).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.heightIn(min = 56.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_back, stringResource(R.string.back), onClick = onBack)
            Text(title, Modifier.padding(start = 4.dp), style = ArtText.brush)
        }
        content()
    }
}

/** 主畫面：上方品牌與帳號選單、五個分頁、客服按鈕。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MainScreen(
    onOpenArticle: (Article, ArticleCollection) -> Unit,
    onOpenPage: (SitePage) -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
) {
    val palette = LocalPalette.current
    val router = LocalApp.current.router
    val focus = LocalFocusManager.current
    val screens = rememberSaveableStateHolder()
    var showsChat by rememberSaveable { mutableStateOf(false) }
    BackHandler(router.tab != AppTab.HOME) { router.tab = AppTab.HOME }
    LaunchedEffect(router.tab, router.section) { focus.clearFocus() }

    Column(
        Modifier.fillMaxSize().paperBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).imePadding(),
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(start = Gutter, end = 9.dp), // 頭像的觸控範圍比圖大 7dp，扣掉後右緣對齊 Gutter
            Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
        ) {
            BrandMark(32.dp)
            Text(stringResource(R.string.app_name), Modifier.weight(1f), style = ArtText.brush)
            AccountMenu(onProfile, onSettings)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // 切換回來時保留捲動位置與輸入的文字
            screens.SaveableStateProvider(router.tab) {
                when (router.tab) {
                    AppTab.HOME -> HomeScreen(onOpenArticle, onOpenPage)
                    AppTab.ARTISTS -> ArtistsScreen(onOpenPage)
                    AppTab.ARTWORKS -> ArtworksScreen(onOpenPage)
                    AppTab.DICTIONARY -> DictionaryScreen(onProfile)
                    AppTab.SEARCH -> SearchScreen()
                }
            }
            // 集字格面板展開時讓出位置
            if (!router.isGridShowing) {
                FloatingActionButton(
                    { showsChat = true }, Modifier.align(Alignment.BottomEnd).padding(Gutter),
                    CircleShape, palette.seal, palette.onSeal,
                ) { Icon(painterResource(R.drawable.ic_chat), stringResource(R.string.open_chat)) }
            }
        }
        // 打字時收起分頁列，讓出空間
        if (!WindowInsets.isImeVisible) TabBar()
    }
    if (showsChat) ChatSheet { showsChat = false }
}

@Composable
private fun TabBar() {
    val palette = LocalPalette.current
    val router = LocalApp.current.router
    NavigationBar(containerColor = palette.surface) {
        Row(Modifier.fillMaxWidth()) { // NavigationBar 的項目間距在 320dp 的手機上會切掉底色
            for (tab in AppTab.entries) {
                NavigationBarItem(
                    router.tab == tab, { router.tab = tab },
                    { Icon(painterResource(tab.icon), null) },
                    label = { LimitedFontScale { Text(stringResource(tab.label), fontSize = 12.sp, maxLines = 1) } },
                    colors = NavigationBarItemDefaults.colors(
                        palette.seal, palette.seal, palette.seal.copy(alpha = 0.14f), palette.ink3, palette.ink3,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AccountMenu(onProfile: () -> Unit, onSettings: () -> Unit) {
    val palette = LocalPalette.current
    val account = LocalApp.current.account
    val member = account.member
    val label = stringResource(R.string.account_menu, member?.name ?: stringResource(R.string.not_logged_in))
    var isOpen by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable { isOpen = true }.semantics { contentDescription = label },
            Alignment.Center,
        ) { Avatar(member, 34.dp) }
        DropdownMenu(isOpen, { isOpen = false }, containerColor = palette.surface) {
            Text(member?.email ?: stringResource(R.string.not_logged_in), Modifier.padding(12.dp, 8.dp), style = ArtText.caption, color = palette.ink3)
            DropdownMenuItem({ Text(stringResource(if (member == null) R.string.log_in_or_register else R.string.profile_and_seals)) }, { isOpen = false; onProfile() })
            DropdownMenuItem({ Text(stringResource(R.string.settings)) }, { isOpen = false; onSettings() })
            if (member != null) {
                DropdownMenuItem({ Text(stringResource(R.string.log_out), color = palette.seal) }, { isOpen = false; account.logOut() })
            }
        }
    }
}
