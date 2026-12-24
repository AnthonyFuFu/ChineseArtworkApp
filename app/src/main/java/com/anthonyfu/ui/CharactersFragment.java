package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.CharacterStore;
import com.anthonyfu.data.Router;
import com.anthonyfu.model.Glyph;
import com.anthonyfu.model.GridSettings;
import com.anthonyfu.ui.widget.CharacterTileView;
import com.anthonyfu.ui.widget.GlyphView;
import com.anthonyfu.ui.widget.GridControls;
import com.anthonyfu.ui.widget.PillRow;
import com.anthonyfu.ui.widget.PoemGridView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 書法字典：輸入一句話，為每個字挑字形，排進集字格。 */
public class CharactersFragment extends ListFragment {
    private static final List<String> EXAMPLES = Arrays.asList("永字八法", "天地玄黃", "上善若水");

    private final CharacterStore store = App.characters();
    private EditText query;
    private View sheet;
    private BottomSheetBehavior<View> behavior;

    public CharactersFragment() {
        super(R.layout.fragment_characters);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prepareSearch(view);
        prepareGrid(view);
        store.results().observe(getViewLifecycleOwner(), changed -> {
            refresh();
            showStyles(view);
        });
        store.selections().observe(getViewLifecycleOwner(), selections -> {
            adapter.rebind(0, 1); // 標題旁的已選字數
            showGrid(view);
        });
        watch(App.content().scriptStyles, () -> showStyles(view));
    }

    // 搜尋列

    private void prepareSearch(View view) {
        query = view.findViewById(R.id.query);
        // 按下「查字」才送出，輸入法選字途中不會一直換結果
        Runnable search = () -> {
            store.setQuery(query.getText().toString());
            Ui.hideKeyboard(requireActivity(), query);
        };
        Ui.onSubmit(query, search);
        view.findViewById(R.id.search).setOnClickListener(button -> search.run());
        store.query().observe(getViewLifecycleOwner(), text -> {
            query.setText(text);
            list.scrollToPosition(0);
            refresh();
        });
    }

    private void showStyles(View view) {
        PillRow pills = view.findViewById(R.id.styles);
        List<String> styles = App.content().scriptStyles.items();
        pills.setVisibility(styles.isEmpty() ? View.GONE : View.VISIBLE);
        pills.show(styles, index -> store.isCategoryOn(styles.get(index)),
                index -> store.toggleCategory(styles.get(index)));
    }

    // 結果

    @Override
    List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        rows.add(Row.full(R.layout.row_page_title, view -> {
            Rows.bindPageTitle(view, R.string.dictionary, R.string.dictionary_description);
            List<Glyph> selections = store.selections().getValue();
            long selected = selections.stream().filter(glyph -> glyph != null).count();
            Ui.text(view, R.id.count, selections.isEmpty() ? null
                    : getString(R.string.selected_count, selected, selections.size()));
        }));
        if (store.characters().isEmpty()) {
            rows.add(emptyState());
        } else if (!store.isReady()) {
            rows.add(Rows.state(store.hasFailed(), () -> {
                store.loadGlyphs();
                retry();
            }));
        } else {
            for (int index = 0; index < store.characters().size(); index++) rows.add(characterRow(index));
        }
        return rows;
    }

    private Row emptyState() {
        String text = store.query().getValue();
        Map<Integer, Runnable> shortcuts = new LinkedHashMap<>();
        shortcuts.put(R.string.to_radicals, () -> App.router().showDictionary(Router.Section.RADICALS));
        shortcuts.put(R.string.to_poetry, () -> App.router().showDictionary(Router.Section.POETRY));
        return Rows.prompt(text.isEmpty() ? getString(R.string.query_empty) : getString(R.string.query_no_han, text),
                R.string.query_description, EXAMPLES, store::setQuery, shortcuts);
    }

    private Row characterRow(int index) {
        String character = store.characters().get(index);
        List<Glyph> glyphs = store.glyphsAt(index);
        return Row.full(R.layout.row_character, view -> {
            view.<CharacterTileView>findViewById(R.id.tile).show(character);
            Ui.text(view, R.id.position, getString(R.string.position, index + 1));
            Ui.text(view, R.id.count, getString(R.string.glyph_count, glyphs.size()));
            Ui.text(view, R.id.empty, !glyphs.isEmpty() ? null
                    : getString(store.isFiltered() ? R.string.no_glyph_filtered : R.string.no_glyph));

            RecyclerView strip = view.findViewById(R.id.glyphs);
            strip.setVisibility(glyphs.isEmpty() ? View.GONE : View.VISIBLE);
            RowAdapter tiles = new RowAdapter();
            List<Row> cells = new ArrayList<>();
            for (Glyph glyph : glyphs) {
                cells.add(Row.full(R.layout.item_glyph, tile -> bindGlyph(tile, glyph, index, tiles)));
            }
            tiles.submit(cells);
            strip.setAdapter(tiles);
            strip.scrollToPosition(Math.max(0, glyphs.indexOf(store.selections().getValue().get(index))));
        });
    }

    private void bindGlyph(View tile, Glyph glyph, int index, RowAdapter tiles) {
        List<Glyph> selections = store.selections().getValue();
        boolean selected = index < selections.size() && selections.get(index) == glyph;
        MaterialCardView card = (MaterialCardView) tile;
        card.setStrokeColor(Ui.color(tile.getContext(), selected ? R.attr.artSeal : R.attr.artHairline));
        card.setStrokeWidth(Ui.dp(tile, selected ? 2 : 1));
        card.setSelected(selected);
        card.setContentDescription(glyph.label());
        card.setOnClickListener(target -> {
            store.select(index, glyph);
            tiles.rebind();
        });
        tile.findViewById(R.id.check).setVisibility(selected ? View.VISIBLE : View.GONE);
        tile.<GlyphView>findViewById(R.id.glyph).show(glyph);
        Ui.text(tile, R.id.font_name, glyph.fontName);
    }

    // 集字格面板

    private void prepareGrid(View view) {
        Router router = App.router();
        sheet = view.findViewById(R.id.sheet);
        behavior = BottomSheetBehavior.from(sheet);
        behavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        behavior.setSaveFlags(BottomSheetBehavior.SAVE_NONE);
        behavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View target, int state) {
                if (state == BottomSheetBehavior.STATE_HIDDEN) router.setGridOpen(false);
                fitSheet();
            }

            @Override
            public void onSlide(@NonNull View target, float offset) {
                fitSheet();
            }
        });
        view.findViewById(R.id.grid_handle).setOnClickListener(handle -> {
            Ui.hideKeyboard(requireActivity(), query);
            router.setGridOpen(true);
        });
        view.findViewById(R.id.grid_close).setOnClickListener(button -> router.setGridOpen(false));

        OnBackPressedCallback back = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                router.setGridOpen(false);
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), back);
        router.gridShowing().observe(getViewLifecycleOwner(), back::setEnabled);
        router.gridOpen().observe(getViewLifecycleOwner(), open -> {
            view.findViewById(R.id.grid_handle).setVisibility(open ? View.GONE : View.VISIBLE);
            boolean hidden = behavior.getState() == BottomSheetBehavior.STATE_HIDDEN;
            if (open && hidden) behavior.setState(BottomSheetBehavior.STATE_HALF_EXPANDED);
            if (!open && !hidden) behavior.setState(BottomSheetBehavior.STATE_HIDDEN);
        });
        App.preferences().gridDefaults().observe(getViewLifecycleOwner(), defaults -> showGrid(view));
    }

    /** 半展開時只使用看得見的高度，並讓清單最後一列不會被面板蓋住。 */
    private void fitSheet() {
        if (list == null) return;
        int hidden = Math.max(0, Math.min(sheet.getTop(), sheet.getHeight()));
        int visible = sheet.getHeight() - hidden;
        sheet.setPadding(sheet.getPaddingLeft(), 0, sheet.getPaddingRight(), hidden + Ui.dp(sheet, 12));
        list.setPadding(list.getPaddingLeft(), 0, list.getPaddingRight(), Math.max(visible, 0) + Ui.dp(sheet, 88));
    }

    private void showGrid(View view) {
        GridSettings settings = App.router().adjustedGrid != null
                ? App.router().adjustedGrid : App.preferences().gridDefaults().getValue();
        List<Glyph> selections = store.selections().getValue();
        int overflow = selections.size() - settings.capacity();
        Ui.text(view, R.id.overflow, overflow > 0 ? getString(R.string.grid_overflow, overflow) : null);
        view.<PoemGridView>findViewById(R.id.grid).show(selections, settings);
        view.<GridControls>findViewById(R.id.grid_controls).show(settings, changed -> {
            App.router().adjustedGrid = changed;
            showGrid(view);
        });
    }
}
