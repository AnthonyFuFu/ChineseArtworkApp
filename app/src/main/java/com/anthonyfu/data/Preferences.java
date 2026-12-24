package com.anthonyfu.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.anthonyfu.model.GridSettings;
import com.anthonyfu.model.Member;
import com.anthonyfu.model.Tone;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.function.Supplier;

/** 個人資料、色調與集字格預設值，記在這台裝置。 */
public class Preferences {
    private static final String MEMBER = "member";
    private static final String GRID = "gridDefaults";
    private static final String TONE = "theme";

    private final Gson gson = new Gson();
    private final SharedPreferences storage;
    private final MutableLiveData<Member> member;
    private final MutableLiveData<GridSettings> gridDefaults;
    private Tone tone;

    public Preferences(Context context) {
        storage = context.getSharedPreferences("preferences", Context.MODE_PRIVATE);
        member = new MutableLiveData<>(read(MEMBER, Member.class, Member::new));
        gridDefaults = new MutableLiveData<>(read(GRID, GridSettings.class, GridSettings::new));
        tone = read(TONE, Tone.class, () -> Tone.LIGHT);
    }

    public LiveData<Member> member() {
        return member;
    }

    public void setMember(Member value) {
        write(MEMBER, value);
        member.setValue(value);
    }

    /** 進入字典時集字格的初始設定。 */
    public LiveData<GridSettings> gridDefaults() {
        return gridDefaults;
    }

    public void setGridDefaults(GridSettings value) {
        write(GRID, value);
        gridDefaults.setValue(value);
    }

    public Tone tone() {
        return tone;
    }

    public void setTone(Tone value) {
        write(TONE, value);
        tone = value;
    }

    private <T> T read(String key, Class<T> type, Supplier<T> fallback) {
        try {
            T value = gson.fromJson(storage.getString(key, null), type);
            return value == null ? fallback.get() : value;
        } catch (JsonParseException e) {
            return fallback.get();
        }
    }

    private void write(String key, Object value) {
        storage.edit().putString(key, gson.toJson(value)).apply();
    }
}
