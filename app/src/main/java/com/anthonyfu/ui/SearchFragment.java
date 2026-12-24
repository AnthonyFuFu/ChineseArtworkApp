package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.Remote;
import com.anthonyfu.model.Artist;
import com.anthonyfu.model.Artwork;
import com.anthonyfu.model.SiteSearch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** 站內搜尋：找藝術家與藝術品。 */
public class SearchFragment extends ListFragment {
    private static final List<String> EXAMPLES = Arrays.asList("蘇軾", "北宋", "故宮");

    private EditText keyword;

    public SearchFragment() {
        super(R.layout.fragment_search);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        keyword = view.findViewById(R.id.keyword);
        keyword.addTextChangedListener(new AfterTextChanged(this::refresh));
        Ui.onSubmit(keyword, () -> Ui.hideKeyboard(requireActivity(), keyword));
        watch(App.content().artists);
        watch(App.content().artworks);
    }

    @Override
    List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        SiteSearch search = new SiteSearch(keyword.getText().toString());
        if (search.isEmpty()) {
            rows.add(Rows.prompt(getString(R.string.search_title), R.string.search_description, EXAMPLES,
                    example -> {
                        keyword.setText(example);
                        keyword.setSelection(example.length());
                    }, Collections.emptyMap()));
            return rows;
        }

        Remote<Artist> allArtists = App.content().artists;
        Remote<Artwork> allArtworks = App.content().artworks;
        // 其中一份失敗時，另一份的結果仍可使用
        Rows.addState(rows, allArtists);
        Rows.addState(rows, allArtworks);
        List<Artist> artists = search.artists(allArtists.items());
        List<Artwork> artworks = search.artworks(allArtworks.items());
        if (!artists.isEmpty()) {
            rows.add(Rows.head("ARTISTS", getString(R.string.artists_found, artists.size())));
            for (Artist artist : artists) rows.add(Rows.artist(artist));
        }
        if (!artworks.isEmpty()) {
            rows.add(Rows.head("COLLECTION", getString(R.string.artworks_found, artworks.size())));
            for (Artwork artwork : artworks) rows.add(Rows.artwork(artwork));
        }
        if (artists.isEmpty() && artworks.isEmpty() && allArtists.isReady() && allArtworks.isReady()) {
            rows.add(Rows.message(getString(R.string.nothing_found), R.attr.artInk2));
        }
        return rows;
    }
}
