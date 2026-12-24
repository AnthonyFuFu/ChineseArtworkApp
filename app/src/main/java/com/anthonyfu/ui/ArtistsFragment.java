package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.model.Artist;

import java.util.ArrayList;
import java.util.List;

/** 藝術家名錄，可依時期篩選。 */
public class ArtistsFragment extends ListFragment {

    public ArtistsFragment() {
        super(R.layout.fragment_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        watch(App.content().artists);
        watch(App.content().artworks); // 頁尾的分類
        watch(App.router().artistPeriod());
    }

    @Override
    List<Row> rows() {
        Artist.Period selected = App.router().artistPeriod().getValue();
        List<Artist.Period> periods = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        periods.add(null);
        labels.add(getString(R.string.all));
        for (Artist.Period period : Artist.Period.values()) {
            periods.add(period);
            labels.add(period.label);
        }

        List<Row> rows = new ArrayList<>();
        rows.add(Rows.hero(R.string.artists_hero_tag, R.string.artists_hero_title,
                R.string.artists_hero_description, R.string.artists_hero_glyph));
        rows.add(Rows.head("ARTISTS", getString(R.string.artists)));
        rows.add(Rows.pills(labels, index -> periods.get(index) == selected,
                index -> App.router().showArtists(periods.get(index))));
        Rows.addState(rows, App.content().artists);
        for (Artist artist : App.content().artists.items()) {
            if (selected == null || artist.period == selected) rows.add(Rows.artist(artist));
        }
        rows.add(Rows.footer());
        return rows;
    }
}
