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
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.anthonyfu.R
import com.anthonyfu.data.AppTab
import com.anthonyfu.model.Article
import com.anthonyfu.model.ResidentArtist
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

/** returns 為 true 時，登入後回到前一頁。 */
@Serializable
private data class ProfileRoute(val returns: Boolean = false)

@Serializable
private data class ResidentRoute(val id: Int)

@Serializable
private object MessagesRoute

/** 沒有的項目為 0，見 ChatScreen。 */
@Serializable
private data class ChatRoute(val roomId: Int = 0, val artistId: Int = 0, val workId: Int = 0)

@Serializable
private object FeedbackRoute

/** 整個 App：分頁主畫面，以及文章、駐站藝術家、訊息、說明頁、設定、登入與個人資料等可推入的頁面。 */
@Composable
fun ArtApp() {
    val navigation = rememberNavController()
    val back: () -> Unit = { navigation.popBackStack() }
    val openArticle = { article: Article, collection: ArticleCollection -> navigation.navigate(ArticleRoute(article.id, collection)) }
    val openFeedback: () -> Unit = { navigation.navigate(FeedbackRoute) }
    val logInAndReturn: () -> Unit = { navigation.navigate(ProfileRoute(returns = true)) }
    val app = LocalApp.current
    val account = app.account
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // App 在畫面上時才更新未讀數
    LaunchedEffect(account.member?.id, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { app.chat.watch(account.member?.id) }
    }
    // 從 Google 回來時 App 可能是重新開啟的，要回到登入頁
    LaunchedEffect(account.isBackFromGoogle) {
        if (!account.isBackFromGoogle) return@LaunchedEffect
        account.isBackFromGoogle = false
        if (navigation.currentDestination?.hasRoute<ProfileRoute>() != true) navigation.navigate(ProfileRoute())
    }
    NavHost(navigation, MainRoute) {
        composable<MainRoute> {
            MainScreen(
                openArticle, { navigation.navigate(ResidentRoute(it.id)) }, { navigation.navigate(SitePageRoute(it.id)) }, openFeedback,
                { navigation.navigate(ProfileRoute()) }, { navigation.navigate(MessagesRoute) }, { navigation.navigate(SettingsRoute) },
            )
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
            Page(page.title, back) { SitePageScreen(page, openFeedback) }
        }
        composable<SettingsRoute> {
            Page(stringResource(R.string.settings), back) { SettingsScreen { navigation.navigate(ProfileRoute()) } }
        }
        composable<ProfileRoute> { entry ->
            val isGuest = account.run { member == null && !isRestoring }
            if (entry.toRoute<ProfileRoute>().returns) {
                LaunchedEffect(account.member != null) { if (account.member != null) back() }
            }
            Page(stringResource(if (isGuest) R.string.log_in_or_register else R.string.profile_and_seals), back) { ProfileScreen() }
        }
        composable<ResidentRoute> { entry ->
            val id = entry.toRoute<ResidentRoute>().id
            Page(stringResource(R.string.residents), back) {
                ResidentArtistScreen(id) { navigation.navigate(ChatRoute(artistId = id, workId = it?.id ?: 0)) }
            }
        }
        composable<MessagesRoute> {
            Page(stringResource(R.string.messages), back) {
                MessagesScreen({ navigation.navigate(ChatRoute(it.id)) }, logInAndReturn) {
                    app.router.showArtists()
                    navigation.popBackStack(MainRoute, false)
                }
            }
        }
        composable<ChatRoute> { entry ->
            val route = entry.toRoute<ChatRoute>()
            Page(chatTitle(route.roomId, route.artistId) ?: stringResource(R.string.messages), back) {
                ChatScreen(route.roomId, route.artistId, route.workId, logInAndReturn)
            }
        }
        composable<FeedbackRoute> { Page(stringResource(R.string.feedback), back) { FeedbackScreen() } }
    }
}

/** 帶返回鍵與標題的頁面。 */
@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().paperBackground(LocalPalette.current).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.heightIn(min = 56.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_back, stringResource(R.string.back), onClick = onBack)
            Text(title, Modifier.padding(start = 4.dp), style = ArtText.brush, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        content()
    }
}

/** 主畫面：上方品牌與帳號選單與五個分頁。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MainScreen(
    onOpenArticle: (Article, ArticleCollection) -> Unit,
    onOpenResident: (ResidentArtist) -> Unit,
    onOpenPage: (SitePage) -> Unit,
    onFeedback: () -> Unit,
    onProfile: () -> Unit,
    onMessages: () -> Unit,
    onSettings: () -> Unit,
) {
    val palette = LocalPalette.current
    val router = LocalApp.current.router
    val focus = LocalFocusManager.current
    val screens = rememberSaveableStateHolder()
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
            AccountMenu(onProfile, onMessages, onFeedback, onSettings)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // 切換回來時保留捲動位置與輸入的文字
            screens.SaveableStateProvider(router.tab) {
                when (router.tab) {
                    AppTab.HOME -> HomeScreen(onOpenArticle, onOpenPage, onFeedback)
                    AppTab.ARTISTS -> ArtistsScreen(onOpenResident, onOpenPage, onFeedback)
                    AppTab.ARTWORKS -> ArtworksScreen(onOpenPage, onFeedback)
                    AppTab.DICTIONARY -> DictionaryScreen(onProfile)
                    AppTab.SEARCH -> SearchScreen()
                }
            }
        }
        // 打字時收起分頁列，讓出空間
        if (!WindowInsets.isImeVisible) TabBar()
    }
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
private fun AccountMenu(onProfile: () -> Unit, onMessages: () -> Unit, onFeedback: () -> Unit, onSettings: () -> Unit) {
    val palette = LocalPalette.current
    val account = LocalApp.current.account
    val member = account.member
    val unread = LocalApp.current.chat.unread
    val name = member?.name ?: stringResource(R.string.not_logged_in)
    val label = stringResource(R.string.account_menu, name) + if (unread > 0) "，" + stringResource(R.string.unread_count, unread) else ""
    var isOpen by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.size(48.dp).clip(CircleShape).clickable { isOpen = true }.semantics { contentDescription = label },
            Alignment.Center,
        ) { Avatar(member, 34.dp) }
        LimitedFontScale { UnreadBadge(unread, Modifier.align(Alignment.TopEnd).clearAndSetSemantics {}) } // 放在圓形的外面才不會被裁掉
        DropdownMenu(isOpen, { isOpen = false }, containerColor = palette.surface) {
            Text(member?.email ?: stringResource(R.string.not_logged_in), Modifier.padding(12.dp, 8.dp), style = ArtText.caption, color = palette.ink3)
            DropdownMenuItem({ Text(stringResource(if (member == null) R.string.log_in_or_register else R.string.profile_and_seals)) }, { isOpen = false; onProfile() })
            DropdownMenuItem(
                { Text(stringResource(R.string.messages)) }, { isOpen = false; onMessages() }, trailingIcon = { UnreadBadge(unread) },
            )
            DropdownMenuItem({ Text(stringResource(R.string.settings)) }, { isOpen = false; onSettings() })
            DropdownMenuItem({ Text(stringResource(R.string.feedback)) }, { isOpen = false; onFeedback() })
            if (member != null) {
                DropdownMenuItem({ Text(stringResource(R.string.log_out), color = palette.seal) }, { isOpen = false; account.logOut() })
            }
        }
    }
}
