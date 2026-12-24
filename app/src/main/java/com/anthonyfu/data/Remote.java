package com.anthonyfu.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.reflect.TypeToken;

import java.util.Collections;
import java.util.List;

/** 一份後端清單與它的載入狀態；只載入一次，失敗可重試。 */
public class Remote<T> {
    public enum State {LOADING, READY, FAILED}

    private final String path;
    private final TypeToken<List<T>> type;
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private List<T> items = Collections.emptyList();

    Remote(String path, TypeToken<List<T>> type) {
        this.path = path;
        this.type = type;
    }

    /** 尚未載入時才會連線；不隨畫面消失而取消，切換分頁不會中斷。 */
    public void load() {
        if (state.getValue() == State.LOADING || state.getValue() == State.READY) return;
        state.setValue(State.LOADING);
        ApiClient.<List<T>>get(path, type.getType(), value -> {
            items = value;
            state.setValue(State.READY);
        }, () -> state.setValue(State.FAILED));
    }

    public LiveData<State> state() {
        return state;
    }

    /** 已載入的資料；尚未載入時為空清單。 */
    public List<T> items() {
        return items;
    }

    public boolean isReady() {
        return state.getValue() == State.READY;
    }

    public boolean hasFailed() {
        return state.getValue() == State.FAILED;
    }
}
