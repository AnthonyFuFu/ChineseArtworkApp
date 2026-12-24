package com.anthonyfu.ui;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.LocaleList;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.model.Tone;
import com.anthonyfu.ui.widget.GlowDrawable;

import java.util.Locale;

/** 套用目前的色調，並讓內容避開狀態列、導覽列與鍵盤。 */
public abstract class BaseActivity extends AppCompatActivity {
    private static final int TABLET_WIDTH = 600;

    private Tone tone;

    /** 介面只有繁體中文，固定用臺灣的字形與標點，不隨手機語言改變。 */
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        LocaleList.setDefault(new LocaleList(Locale.TAIWAN)); // 決定系統字體用哪一地的字形
        Configuration configuration = new Configuration();
        configuration.setLocale(Locale.TAIWAN);
        applyOverrideConfiguration(configuration);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        tone = App.preferences().tone();
        setTheme(tone.style);
        super.onCreate(savedInstanceState);
        // 手機橫放時高度不足以容納固定的搜尋列與分頁列；平板不受限
        if (getResources().getConfiguration().smallestScreenWidthDp < TABLET_WIDTH) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
        getWindow().setBackgroundDrawable(GlowDrawable.paper(this));
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    }

    /** 版面最外層的 id 必須是 root。 */
    protected void showLayout(int layout) {
        setContentView(layout);
        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right,
                    placeBottomBar(bars.bottom, insets.isVisible(WindowInsetsCompat.Type.ime())));
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** 有底部列的頁面自行留白，並回傳內容還需要留的高度。 */
    protected int placeBottomBar(int inset, boolean keyboardVisible) {
        return inset;
    }

    /** 帶返回鍵與標題的頁面。 */
    protected void showPage(int title) {
        showLayout(R.layout.activity_page);
        this.<android.widget.TextView>findViewById(R.id.bar_title).setText(title);
        findViewById(R.id.back).setOnClickListener(view -> finish());
    }

    @Override
    protected void onStart() {
        super.onStart();
        // 在設定頁換過色調，返回時重新套用
        if (tone != App.preferences().tone()) recreate();
    }
}
