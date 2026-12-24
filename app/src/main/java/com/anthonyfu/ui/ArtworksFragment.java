package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.model.Artwork;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 藝術品收藏，可依分類篩選。 */
public class ArtworksFragment extends ListFragment {

    public ArtworksFragment() {
        super(R.layout.fragment_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        watch(App.content().artworks);
        watch(App.router().artworkCategory());
    }

    @Override
    List<Row> rows() {
        String selected = App.router().artworkCategory().getValue();
        Map<String, String> categories = App.content().artworkCategories();
        List<String> codes = new ArrayList<>(categories.keySet());
        List<String> labels = new ArrayList<>(categories.values());
        codes.add(0, null);
        labels.add(0, getString(R.string.all));

        List<Row> rows = new ArrayList<>();
        rows.add(Rows.hero(R.string.artworks_hero_tag, R.string.artworks_hero_title,
                R.string.artworks_hero_description, R.string.seal_mark));
        rows.add(Rows.head("COLLECTION", getString(R.string.artworks)));
        rows.add(Rows.pills(labels, index -> Objects.equals(codes.get(index), selected),
                index -> App.router().showArtworks(codes.get(index))));
        Rows.addState(rows, App.content().artworks);
        for (Artwork artwork : App.content().artworks.items()) {
            if (selected == null || selected.equals(artwork.categoryCode)) rows.add(Rows.artwork(artwork));
        }
        rows.add(Rows.footer());
        return rows;
    }
}
