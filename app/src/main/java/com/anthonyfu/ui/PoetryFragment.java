package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.Router;
import com.anthonyfu.model.Dynasty;
import com.anthonyfu.model.Poem;
import com.anthonyfu.model.Poet;
import com.anthonyfu.ui.widget.PillRow;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** 詩詞選字：選朝代、作者，點一首詩，把整首的字帶到字典。 */
public class PoetryFragment extends ListFragment {
    /** 還沒選過朝代時先顯示的朝代。 */
    private static final String DEFAULT_DYNASTY = "唐";
    private static final int POET_WIDTH = 112;
    private static final int POEM_WIDTH = 300;

    public PoetryFragment() {
        super(R.layout.fragment_poetry);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        watch(App.content().dynasties);
    }

    @Override
    void refresh() {
        super.refresh();
        List<Dynasty> dynasties = App.content().dynasties.items();
        Dynasty selected = dynasty();
        ((View) requireView().findViewById(R.id.dynasties).getParent())
                .setVisibility(dynasties.isEmpty() ? View.GONE : View.VISIBLE);
        requireView().<PillRow>findViewById(R.id.dynasties).show(
                dynasties.stream().map(dynasty -> dynasty.name).collect(Collectors.toList()),
                index -> dynasties.get(index) == selected,
                index -> {
                    App.router().dynastyId = dynasties.get(index).id;
                    App.router().poetId = null;
                    refresh();
                    list.scrollToPosition(0);
                });
    }

    private static Dynasty dynasty() {
        List<Dynasty> dynasties = App.content().dynasties.items();
        Integer id = App.router().dynastyId;
        Dynasty fallback = dynasties.isEmpty() ? null : dynasties.get(0);
        for (Dynasty dynasty : dynasties) {
            if (id != null && dynasty.id == id) return dynasty;
            if (dynasty.name.equals(DEFAULT_DYNASTY)) fallback = dynasty;
        }
        return fallback;
    }

    private static Poet poet(Dynasty dynasty) {
        Integer id = App.router().poetId;
        for (Poet poet : dynasty.authors) {
            if (id != null && poet.id == id) return poet;
        }
        return dynasty.authors.isEmpty() ? null : dynasty.authors.get(0);
    }

    @Override
    List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        rows.add(Rows.pageTitle(R.string.poetry, R.string.poetry_description));
        Rows.addState(rows, App.content().dynasties);
        Dynasty dynasty = dynasty();
        if (dynasty == null) return rows;
        rows.add(Rows.message(dynasty.description, R.attr.artInk3));
        Poet selected = poet(dynasty);
        for (Poet poet : dynasty.authors) {
            rows.add(Row.cell(R.layout.item_poet, POET_WIDTH, view -> bindPoet(view, poet, poet == selected)));
        }
        if (selected == null) return rows;
        rows.add(Row.full(R.layout.row_poet, view -> {
            Ui.text(view, R.id.name, selected.name);
            Ui.text(view, R.id.aliases, selected.aliases());
            Ui.text(view, R.id.description, selected.description);
        }));
        for (Poem poem : selected.poems) rows.add(Row.cell(R.layout.card_poem, POEM_WIDTH, view -> bindPoem(view, poem)));
        return rows;
    }

    private void bindPoet(View view, Poet poet, boolean active) {
        view.setBackground(Ui.rounded(
                Ui.color(view.getContext(), active ? R.attr.artSeal : R.attr.artSurfaceSunken), Ui.dp(view, 12)));
        view.setSelected(active);
        view.setContentDescription(getString(R.string.poem_count, poet.name, poet.poems.size()));
        view.setOnClickListener(target -> {
            App.router().poetId = poet.id;
            refresh();
        });
        Ui.text(view, R.id.name, poet.name);
        Ui.text(view, R.id.count, String.valueOf(poet.poems.size()));
        view.<TextView>findViewById(R.id.name).setTextColor(
                Ui.color(view.getContext(), active ? R.attr.artOnSeal : R.attr.artInk));
        view.<TextView>findViewById(R.id.count).setTextColor(
                Ui.color(view.getContext(), active ? R.attr.artOnSeal : R.attr.artInk3));
    }

    private void bindPoem(View view, Poem poem) {
        Ui.text(view, R.id.title, poem.title);
        Ui.text(view, R.id.category, poem.category);
        Ui.text(view, R.id.content, poem.content);
        view.setOnClickListener(target -> {
            App.characters().setQuery(poem.queryText());
            App.router().showDictionary(Router.Section.CHARACTERS);
        });
    }
}
