package com.anthonyfu;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.PopupMenu;

import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;

import com.anthonyfu.data.Router;
import com.anthonyfu.ui.ArtistsFragment;
import com.anthonyfu.ui.ArtworksFragment;
import com.anthonyfu.ui.BaseActivity;
import com.anthonyfu.ui.ChatDialog;
import com.anthonyfu.ui.DictionaryFragment;
import com.anthonyfu.ui.HomeFragment;
import com.anthonyfu.ui.ProfileActivity;
import com.anthonyfu.ui.Screens;
import com.anthonyfu.ui.SearchFragment;
import com.anthonyfu.ui.SettingsActivity;
import com.anthonyfu.ui.Ui;
import com.anthonyfu.ui.widget.AvatarView;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** 主畫面：上方品牌與帳號選單、五個分頁、客服按鈕。 */
public class MainActivity extends BaseActivity {
    private static final String CHAT = "chat";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showLayout(R.layout.activity_main);
        Router router = App.router();

        OnBackPressedCallback back = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                router.setTab(R.id.tab_home);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, back);

        BottomNavigationView tabs = findViewById(R.id.tabs);
        tabs.setOnItemSelectedListener(item -> {
            router.setTab(item.getItemId());
            return true;
        });
        router.tab().observe(this, id -> {
            tabs.setSelectedItemId(id);
            back.setEnabled(id != R.id.tab_home);
            Ui.hideKeyboard(this, tabs);
            Screens.show(getSupportFragmentManager(), R.id.container,
                    getResources().getResourceEntryName(id), () -> create(id));
        });

        View chat = findViewById(R.id.chat);
        chat.setOnClickListener(view -> {
            if (getSupportFragmentManager().findFragmentByTag(CHAT) == null) {
                new ChatDialog().show(getSupportFragmentManager(), CHAT);
            }
        });
        // 集字格面板展開時讓出位置
        router.gridShowing().observe(this, showing -> chat.setVisibility(showing ? View.GONE : View.VISIBLE));

        AvatarView avatar = findViewById(R.id.avatar);
        App.preferences().member().observe(this, member -> {
            avatar.show(member);
            avatar.setContentDescription(getString(R.string.account_menu, member.displayName));
        });
        avatar.setOnClickListener(this::showAccountMenu);
    }

    private static Fragment create(int tab) {
        if (tab == R.id.tab_artists) return new ArtistsFragment();
        if (tab == R.id.tab_artworks) return new ArtworksFragment();
        if (tab == R.id.tab_dictionary) return new DictionaryFragment();
        if (tab == R.id.tab_search) return new SearchFragment();
        return new HomeFragment();
    }

    private void showAccountMenu(View avatar) {
        PopupMenu menu = new PopupMenu(this, avatar);
        menu.inflate(R.menu.account);
        menu.setOnMenuItemClickListener(item -> {
            boolean profile = item.getItemId() == R.id.profile;
            startActivity(new Intent(this, profile ? ProfileActivity.class : SettingsActivity.class));
            return true;
        });
        menu.show();
    }

    /** 分頁列延伸到螢幕底部；打字時收起，讓出空間。 */
    @Override
    protected int placeBottomBar(int inset, boolean keyboardVisible) {
        View tabs = findViewById(R.id.tabs);
        tabs.setVisibility(keyboardVisible ? View.GONE : View.VISIBLE);
        tabs.setPadding(0, 0, 0, inset);
        return keyboardVisible ? inset : 0;
    }
}
