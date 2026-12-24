package com.anthonyfu.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.anthonyfu.model.Glyph;
import com.anthonyfu.model.Han;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 正在查的字與每個字選定的字形。
 * 字典、部首與詩詞共用，切換時會保留。
 */
public class CharacterStore {

    /** 後端回傳的一個字與它的字形。 */
    static class Entry {
        static class Font {
            String category;
            String fontName;
            String imageUrl;
        }

        String character;
        List<Font> fonts;
    }

    /** 查詢一批字；測試時可替換。 */
    interface Source {
        void fetch(String characters, Consumer<List<Entry>> onSuccess, Runnable onFailure);
    }

    /** 後端一次最多查詢的字數。 */
    static final int BATCH_SIZE = 300;

    private final Source source;

    private String query = "";
    private List<String> characters = Collections.emptyList();
    /** 勾選的書體，空集合代表全部。 */
    private final Set<String> categories = new HashSet<>();
    /** 查過的字；字典沒有收錄的字為空清單。 */
    private final Map<String, List<Glyph>> glyphs = new HashMap<>();
    /** 每一列選到的字形，第 N 列固定對應集字格的第 N 格。 */
    private List<Glyph> savedSelections = Collections.emptyList();
    private boolean failed;
    /** 目前這次查詢的編號；換了文字後，舊查詢不再影響狀態。 */
    private int generation;

    private final MutableLiveData<String> queryChanges = new MutableLiveData<>("");
    private final MutableLiveData<Boolean> resultChanges = new MutableLiveData<>();
    private final MutableLiveData<List<Glyph>> selectionChanges = new MutableLiveData<>(Collections.emptyList());

    public CharacterStore() {
        this((characters, onSuccess, onFailure) -> ApiClient.get(
                "dictionary/characters?q=" + ApiClient.encode(characters),
                new TypeToken<List<Entry>>() {
                }.getType(), onSuccess, onFailure));
    }

    CharacterStore(Source source) {
        this.source = source;
    }

    /** 要查的文字，可包含標點；只有漢字會被列出。 */
    public LiveData<String> query() {
        return queryChanges;
    }

    /** 清單需要重畫：文字、書體篩選或載入狀態改變。 */
    public LiveData<Boolean> results() {
        return resultChanges;
    }

    /** 每一列選到的字形，沒有選的為 null。 */
    public LiveData<List<Glyph>> selections() {
        return selectionChanges;
    }

    public void setQuery(String text) {
        if (text.equals(query)) return;
        query = text;
        characters = Han.split(text);
        queryChanges.setValue(text);
        selectionChanges.setValue(currentSelections());
        loadGlyphs();
    }

    public List<String> characters() {
        return characters;
    }

    public boolean hasFailed() {
        return failed;
    }

    /** 目前文字的字形是否都查好了。 */
    public boolean isReady() {
        return glyphs.keySet().containsAll(characters);
    }

    /** 某一格依書體篩選後的字形；只影響清單，不影響已填進集字格的字。 */
    public List<Glyph> glyphsAt(int index) {
        List<Glyph> filtered = new ArrayList<>();
        for (Glyph glyph : glyphs.getOrDefault(characters.get(index), Collections.emptyList())) {
            if (categories.isEmpty() || categories.contains(glyph.category)) filtered.add(glyph);
        }
        return filtered;
    }

    /** 改變搜尋文字後，只有同位置且同一個字的選擇仍然有效。 */
    private List<Glyph> currentSelections() {
        List<Glyph> selections = new ArrayList<>();
        for (int index = 0; index < characters.size(); index++) {
            Glyph saved = index < savedSelections.size() ? savedSelections.get(index) : null;
            selections.add(saved != null && saved.character.equals(characters.get(index)) ? saved : null);
        }
        return selections;
    }

    /** 向後端查詢還沒查過的字；失敗後可再次呼叫重試。 */
    public void loadGlyphs() {
        failed = false;
        generation++;
        resultChanges.setValue(true);
        Set<String> missing = new LinkedHashSet<>(characters);
        missing.removeAll(glyphs.keySet());
        loadNext(new ArrayList<>(missing), generation);
    }

    private void loadNext(List<String> missing, int current) {
        if (missing.isEmpty() || current != generation) return;
        List<String> batch = missing.subList(0, Math.min(BATCH_SIZE, missing.size()));
        source.fetch(String.join("", batch), entries -> {
            for (String character : batch) glyphs.put(character, Collections.emptyList());
            for (Entry entry : entries) glyphs.put(entry.character, toGlyphs(entry));
            resultChanges.setValue(true);
            loadNext(missing.subList(batch.size(), missing.size()), current);
        }, () -> {
            if (current != generation) return;
            failed = true;
            resultChanges.setValue(true);
        });
    }

    private static List<Glyph> toGlyphs(Entry entry) {
        List<Glyph> glyphs = new ArrayList<>();
        for (Entry.Font font : entry.fonts) {
            glyphs.add(new Glyph(entry.character, font.category, font.fontName, ApiClient.imageUrl(font.imageUrl)));
        }
        return glyphs;
    }

    public void select(int index, Glyph glyph) {
        List<Glyph> selections = currentSelections();
        if (index >= selections.size()) return;
        selections.set(index, glyph);
        savedSelections = selections;
        selectionChanges.setValue(selections);
    }

    public boolean isFiltered() {
        return !categories.isEmpty();
    }

    public boolean isCategoryOn(String category) {
        return categories.contains(category);
    }

    public void toggleCategory(String category) {
        if (!categories.remove(category)) categories.add(category);
        resultChanges.setValue(true);
    }

    // 部首頁「要寫的字」

    public void append(String character) {
        setQuery(String.join("", characters) + character);
    }

    public void removeAt(int index) {
        List<String> remaining = new ArrayList<>(characters);
        remaining.remove(index);
        setQuery(String.join("", remaining));
    }

    public void clear() {
        setQuery("");
    }
}
