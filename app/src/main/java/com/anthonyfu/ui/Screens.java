package com.anthonyfu.ui;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import java.util.function.Supplier;

/** 以顯示／隱藏切換畫面，切換回來時保留捲動位置與輸入的文字。 */
public final class Screens {

    private Screens() {
    }

    public static void show(FragmentManager manager, int container, String tag, Supplier<Fragment> create) {
        FragmentTransaction transaction = manager.beginTransaction();
        for (Fragment fragment : manager.getFragments()) {
            if (fragment.getId() == container && !tag.equals(fragment.getTag())) transaction.hide(fragment);
        }
        Fragment target = manager.findFragmentByTag(tag);
        if (target == null) {
            transaction.add(container, create.get(), tag);
        } else {
            transaction.show(target);
        }
        transaction.commitNow();
    }
}
