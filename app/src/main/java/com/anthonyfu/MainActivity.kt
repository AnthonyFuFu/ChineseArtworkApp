package com.anthonyfu

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import com.anthonyfu.ui.ArtApp
import com.anthonyfu.ui.theme.ArtTheme
import com.anthonyfu.ui.theme.LocalApp
import java.util.Locale

class MainActivity : ComponentActivity() {

    /** 介面只有繁體中文，固定用臺灣的字形與標點，不隨手機語言改變。 */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        LocaleList.setDefault(LocaleList(Locale.TAIWAN)) // 決定系統字體用哪一地的字形
        applyOverrideConfiguration(Configuration().apply { setLocale(Locale.TAIWAN) })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 手機橫放時高度不足以容納固定的搜尋列與分頁列；平板不受限
        if (resources.configuration.smallestScreenWidthDp < TABLET_WIDTH) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        enableEdgeToEdge()
        val state = (application as App).state
        if (savedInstanceState == null) handleReturn(intent)
        setContent {
            val palette = state.preferences.tone.palette
            LaunchedEffect(palette) {
                window.setBackgroundDrawable(palette.paper.toArgb().toDrawable())
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !palette.isDark
                    isAppearanceLightNavigationBars = !palette.isDark
                }
            }
            CompositionLocalProvider(LocalApp provides state) {
                ArtTheme(palette) { ArtApp() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleReturn(intent)
    }

    /** 從瀏覽器的 Google 登入回來。 */
    private fun handleReturn(intent: Intent) {
        val link = intent.data ?: return
        if (link.host == "google" && link.isHierarchical) {
            (application as App).state.account.returnFromGoogle(link.getQueryParameter("google"), link.getQueryParameter("google_error"))
        }
    }

    private companion object {
        const val TABLET_WIDTH = 600
    }
}
