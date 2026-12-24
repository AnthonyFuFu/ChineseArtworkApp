package com.anthonyfu.ui;

import android.text.Editable;
import android.text.TextWatcher;

/** 只在意文字改變之後的 TextWatcher。 */
class AfterTextChanged implements TextWatcher {
    private final Runnable action;

    AfterTextChanged(Runnable action) {
        this.action = action;
    }

    @Override
    public void beforeTextChanged(CharSequence text, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence text, int start, int before, int count) {
    }

    @Override
    public void afterTextChanged(Editable text) {
        action.run();
    }
}
