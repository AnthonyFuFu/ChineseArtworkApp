package com.anthonyfu.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.Preferences;
import com.anthonyfu.model.GridSettings;
import com.anthonyfu.model.Tone;
import com.anthonyfu.ui.widget.AvatarView;
import com.anthonyfu.ui.widget.GlowDrawable;
import com.anthonyfu.ui.widget.GridControls;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

/** 帳號設定：色調、集字格預設值，以及個人資料的入口。 */
public class SettingsActivity extends BaseActivity {
    private static final int TONE_WIDTH = 140;

    private final Preferences preferences = App.preferences();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showPage(R.string.account_settings);
        getLayoutInflater().inflate(R.layout.settings, findViewById(R.id.container));
        Rows.bindPageTitle(findViewById(R.id.scroll), R.string.account_settings, R.string.settings_description);

        RowAdapter tones = new RowAdapter();
        tones.attachTo(findViewById(R.id.tones));
        List<Row> rows = new ArrayList<>();
        for (Tone tone : Tone.values()) {
            rows.add(Row.cell(R.layout.item_tone, TONE_WIDTH, view -> bindTone(view, tone)));
        }
        tones.submit(rows);

        preferences.gridDefaults().observe(this, settings ->
                this.<GridControls>findViewById(R.id.grid_controls).show(settings, this::setGridDefaults));
        findViewById(R.id.reset).setOnClickListener(button -> setGridDefaults(new GridSettings()));

        preferences.member().observe(this, member -> {
            this.<AvatarView>findViewById(R.id.avatar).show(member);
            Ui.text(findViewById(R.id.profile), R.id.name, member.displayName);
            Ui.text(findViewById(R.id.profile), R.id.email, member.email);
        });
        findViewById(R.id.profile).setOnClickListener(
                view -> startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void setGridDefaults(GridSettings settings) {
        App.router().adjustedGrid = null; // 字典面板改從新的預設值開始
        preferences.setGridDefaults(settings);
    }

    /** 以該色調的主題畫縮圖，與實際畫面一致。 */
    private void bindTone(View view, Tone tone) {
        boolean selected = preferences.tone() == tone;
        Ui.text(view, R.id.name, tone.label);
        Ui.text(view, R.id.pigment, tone.pigment);
        ViewGroup container = view.findViewById(R.id.preview);
        container.removeAllViews();
        ContextThemeWrapper themed = new ContextThemeWrapper(this, tone.style);
        View preview = LayoutInflater.from(themed).inflate(R.layout.view_tone_preview, container, false);
        preview.findViewById(R.id.panel).setBackground(GlowDrawable.hero(themed));
        preview.findViewById(R.id.check).setVisibility(selected ? View.VISIBLE : View.GONE);
        if (selected) {
            MaterialCardView card = (MaterialCardView) preview;
            card.setStrokeColor(Ui.color(themed, R.attr.artSeal));
            card.setStrokeWidth(Ui.dp(view, 2));
        }
        container.addView(preview);
        view.setSelected(selected);
        view.setOnClickListener(target -> {
            if (preferences.tone() == tone) return;
            preferences.setTone(tone);
            recreate();
        });
    }
}
