package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.CharacterStore;
import com.anthonyfu.data.Router;
import com.anthonyfu.model.Han;
import com.anthonyfu.model.Radical;
import com.anthonyfu.ui.widget.CharacterTileView;
import com.anthonyfu.ui.widget.PillRow;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 部首檢字：選部首、點字，收集好要寫的字再帶到字典。 */
public class RadicalsFragment extends ListFragment {
    private static final String DEFAULT_RADICAL = "水";
    private static final String STATE_RADICAL = "radical";
    private static final String STATE_STROKES = "strokes";
    private static final int RADICAL_WIDTH = 56;
    private static final int CHARACTER_WIDTH = 46;
    private static final int ALL = 0;

    private final CharacterStore store = App.characters();
    /** 選到的部首所屬的字，在詳細卡片裡自己捲動。 */
    private final RowAdapter characters = new RowAdapter();
    private Set<String> picked = new HashSet<>();
    private String selected = DEFAULT_RADICAL;
    private int strokes = ALL;
    private boolean lookupMissed;

    public RadicalsFragment() {
        super(R.layout.fragment_radicals);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (savedInstanceState != null) {
            selected = savedInstanceState.getString(STATE_RADICAL, DEFAULT_RADICAL);
            strokes = savedInstanceState.getInt(STATE_STROKES, ALL);
        }
        EditText lookup = view.findViewById(R.id.lookup);
        lookup.addTextChangedListener(new AfterTextChanged(() -> findRadical(lookup.getText().toString())));
        Ui.onSubmit(lookup, () -> Ui.hideKeyboard(requireActivity(), lookup));
        view.findViewById(R.id.tray_search).setOnClickListener(
                button -> App.router().showDictionary(Router.Section.CHARACTERS));

        watch(App.content().radicals, () -> {
            showCharacters();
            showStrokes();
            refresh();
        });
        store.query().observe(getViewLifecycleOwner(), query -> {
            picked = new HashSet<>(store.characters());
            characters.rebind();
            showTray(view);
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(STATE_RADICAL, selected);
        state.putInt(STATE_STROKES, strokes);
    }

    private List<Radical> radicals() {
        return App.content().radicals.items();
    }

    private Radical selectedRadical() {
        for (Radical radical : radicals()) {
            if (radical.radical.equals(selected)) return radical;
        }
        return null;
    }

    // 反查與筆畫篩選

    /** 以輸入的最後一個漢字反查；輸入法組字中還沒有漢字，不會誤判為查不到。 */
    private void findRadical(String text) {
        if (!App.content().radicals.isReady()) return;
        List<String> input = Han.split(text);
        boolean missed = lookupMissed;
        lookupMissed = false;
        if (!input.isEmpty()) {
            Radical found = Radical.containing(radicals(), input.get(input.size() - 1));
            if (found != null) {
                strokes = ALL;
                showStrokes();
                select(found);
                return;
            }
            lookupMissed = true;
        }
        if (missed != lookupMissed) refresh();
    }

    private void showStrokes() {
        List<Integer> counts = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        counts.add(ALL);
        labels.add(getString(R.string.all));
        for (Radical radical : radicals()) {
            if (counts.get(counts.size() - 1) == radical.strokes) continue;
            counts.add(radical.strokes);
            labels.add(String.valueOf(radical.strokes));
        }
        requireView().<PillRow>findViewById(R.id.strokes).show(labels, index -> counts.get(index) == strokes, index -> {
            strokes = counts.get(index);
            showStrokes();
            refresh();
        });
    }

    // 部首表

    @Override
    List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        rows.add(Rows.pageTitle(R.string.radicals, R.string.radicals_description));
        if (lookupMissed) rows.add(Rows.message(getString(R.string.lookup_missed), R.attr.artSeal));
        Rows.addState(rows, App.content().radicals);
        Radical current = selectedRadical();
        if (current != null) rows.add(Row.full(R.layout.row_radical_detail, view -> bindDetail(view, current)));
        int group = ALL;
        for (Radical radical : radicals()) {
            if (strokes != ALL && radical.strokes != strokes) continue;
            if (radical.strokes != group) {
                group = radical.strokes;
                rows.add(Rows.message(Radical.strokeLabel(group), R.attr.artInk3));
            }
            rows.add(Row.cell(R.layout.item_radical, RADICAL_WIDTH, view -> bindRadical(view, radical)));
        }
        return rows;
    }

    private void bindRadical(View view, Radical radical) {
        boolean active = radical.radical.equals(selected);
        int color = Ui.color(view.getContext(), active ? R.attr.artOnSeal : R.attr.artInk);
        view.setBackground(active
                ? Ui.rounded(Ui.color(view.getContext(), R.attr.artSeal), Ui.dp(view, 12)) : null);
        view.setSelected(active);
        view.setContentDescription(getString(R.string.radical_title, radical.radical));
        view.setOnClickListener(target -> select(radical));
        Ui.text(view, R.id.text, radical.radical);
        Ui.text(view, R.id.variants, radical.variants);
        view.<TextView>findViewById(R.id.text).setTextColor(color);
        view.<TextView>findViewById(R.id.variants).setTextColor(color);
    }

    private void select(Radical radical) {
        selected = radical.radical;
        showCharacters();
        refresh();
        // 字表排在部首表上方，捲過去才看得到結果
        list.stopScroll();
        ((GridLayoutManager) list.getLayoutManager()).scrollToPositionWithOffset(1, 0);
    }

    // 所屬的字

    private void bindDetail(View view, Radical radical) {
        view.<CharacterTileView>findViewById(R.id.tile).show(radical.radical);
        Ui.text(view, R.id.title, getString(R.string.radical_title, radical.radical));
        String info = getString(R.string.radical_info, radical.strokes, radical.count());
        Ui.text(view, R.id.description, radical.variants.isEmpty() ? info
                : info + "\n" + getString(R.string.radical_variants, radical.variants));
        RecyclerView grid = view.findViewById(R.id.characters);
        if (grid.getAdapter() != characters) characters.attachTo(grid);
    }

    private void showCharacters() {
        Radical radical = selectedRadical();
        if (radical == null) return;
        List<Row> rows = new ArrayList<>();
        if (radical.groups.isEmpty()) rows.add(Rows.message(getString(R.string.radical_empty), R.attr.artInk3));
        for (Radical.Group group : radical.groups) {
            rows.add(Rows.message(group.label(), R.attr.artInk3));
            for (String character : group.characters) {
                rows.add(Row.cell(R.layout.item_character, CHARACTER_WIDTH, view -> {
                    TextView text = (TextView) view;
                    text.setText(character);
                    text.setTextColor(Ui.color(view.getContext(),
                            picked.contains(character) ? R.attr.artSeal : R.attr.artInk));
                    text.setContentDescription(getString(R.string.add_character, character));
                    text.setOnClickListener(target -> store.append(character));
                }));
            }
        }
        characters.submit(rows);
    }

    // 底部的「要寫的字」，與字典頁共用同一份文字

    private void showTray(View view) {
        List<String> written = store.characters();
        boolean empty = written.isEmpty();
        view.findViewById(R.id.tray_hint).setVisibility(empty ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.tray_scroll).setVisibility(empty ? View.GONE : View.VISIBLE);
        Button search = view.findViewById(R.id.tray_search);
        search.setVisibility(empty ? View.GONE : View.VISIBLE);
        search.setText(getString(R.string.tray_search, written.size()));

        LinearLayout tray = view.findViewById(R.id.tray);
        boolean added = written.size() > tray.getChildCount();
        while (tray.getChildCount() > written.size()) tray.removeViewAt(tray.getChildCount() - 1);
        while (tray.getChildCount() < written.size()) {
            CharacterTileView tile = new CharacterTileView(requireContext(), null);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(Ui.dp(view, 44), Ui.dp(view, 44));
            params.setMarginEnd(Ui.dp(view, 4));
            tray.addView(tile, params);
        }
        for (int index = 0; index < written.size(); index++) {
            int position = index;
            CharacterTileView tile = (CharacterTileView) tray.getChildAt(index);
            tile.show(written.get(index));
            tile.setContentDescription(getString(R.string.remove_character, written.get(index)));
            tile.setOnClickListener(target -> store.removeAt(position));
            tile.setOnLongClickListener(target -> {
                PopupMenu menu = new PopupMenu(requireContext(), tile);
                menu.getMenu().add(R.string.clear);
                menu.setOnMenuItemClickListener(item -> {
                    store.clear();
                    return true;
                });
                menu.show();
                return true;
            });
        }
        // 新加入的字保持可見
        HorizontalScrollView scroll = view.findViewById(R.id.tray_scroll);
        if (added) scroll.post(() -> scroll.smoothScrollTo(tray.getWidth(), 0));
    }
}
