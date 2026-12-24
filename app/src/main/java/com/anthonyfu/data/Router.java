package com.anthonyfu.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.anthonyfu.R;
import com.anthonyfu.model.Artist;
import com.anthonyfu.model.GridSettings;

/** 目前的分頁，以及各分頁選到的項目；頁尾與捷徑會跨分頁切換。 */
public class Router {

    /** 字典分頁裡的三個工具。 */
    public enum Section {
        CHARACTERS("字典"), RADICALS("部首"), POETRY("詩詞");

        public final String label;

        Section(String label) {
            this.label = label;
        }
    }

    private final MutableLiveData<Integer> tab = new MutableLiveData<>(R.id.tab_home);
    private final MutableLiveData<Artist.Period> artistPeriod = new MutableLiveData<>();
    private final MutableLiveData<String> artworkCategory = new MutableLiveData<>();
    private final MutableLiveData<Section> section = new MutableLiveData<>(Section.CHARACTERS);

    private final MutableLiveData<Boolean> gridOpen = new MutableLiveData<>(false);
    private final MediatorLiveData<Boolean> gridShowing = new MediatorLiveData<>();

    /** 集字格面板上的調整，不會改到帳號設定的預設值；null 代表還沒調整過。 */
    public GridSettings adjustedGrid;
    /** 詩詞頁選到的朝代與作者；null 時採預設。 */
    public Integer dynastyId;
    public Integer poetId;

    public Router() {
        gridShowing.addSource(tab, value -> updateGridShowing());
        gridShowing.addSource(section, value -> updateGridShowing());
        gridShowing.addSource(gridOpen, value -> updateGridShowing());
    }

    private void updateGridShowing() {
        gridShowing.setValue(gridOpen.getValue() && tab.getValue() == R.id.tab_dictionary
                && section.getValue() == Section.CHARACTERS);
    }

    public LiveData<Boolean> gridOpen() {
        return gridOpen;
    }

    public void setGridOpen(boolean open) {
        if (gridOpen.getValue() != open) gridOpen.setValue(open);
    }

    /** 集字格面板正顯示在畫面上。 */
    public LiveData<Boolean> gridShowing() {
        return gridShowing;
    }

    public LiveData<Integer> tab() {
        return tab;
    }

    public void setTab(int id) {
        if (tab.getValue() != id) tab.setValue(id);
    }

    /** null 為全部。 */
    public LiveData<Artist.Period> artistPeriod() {
        return artistPeriod;
    }

    /** 分類代碼，null 為全部。 */
    public LiveData<String> artworkCategory() {
        return artworkCategory;
    }

    public LiveData<Section> section() {
        return section;
    }

    public void showArtists(Artist.Period period) {
        artistPeriod.setValue(period);
        setTab(R.id.tab_artists);
    }

    public void showArtworks(String category) {
        artworkCategory.setValue(category);
        setTab(R.id.tab_artworks);
    }

    public void showDictionary(Section value) {
        section.setValue(value);
        setTab(R.id.tab_dictionary);
    }
}
