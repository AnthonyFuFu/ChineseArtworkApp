package com.anthonyfu.ui.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import com.anthonyfu.R;
import com.anthonyfu.model.GridSettings;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** 集字格的調整項目；字典的面板與帳號設定共用。 */
public class GridControls extends LinearLayout {
    private static final List<String> GUIDES =
            Arrays.stream(GridSettings.Guide.values()).map(guide -> guide.label).collect(Collectors.toList());
    private static final List<String> RATIOS =
            Arrays.stream(GridSettings.Ratio.values()).map(ratio -> ratio.label).collect(Collectors.toList());

    public GridControls(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        inflate(context, R.layout.view_grid_controls, this);
    }

    /** 每次調整都會以新的設定呼叫 onChange，原本的設定不會被改動。 */
    public void show(GridSettings settings, Consumer<GridSettings> onChange) {
        stepper(R.id.columns, R.string.columns, settings.columns, 1, GridSettings.MAX_COLUMNS,
                value -> change(settings, onChange, next -> next.columns = value));
        stepper(R.id.rows, R.string.rows, settings.rows, 1, GridSettings.MAX_ROWS,
                value -> change(settings, onChange, next -> next.setRows(value)));
        stepper(R.id.empty_rows, R.string.empty_rows, settings.emptyRows, 0, settings.rows,
                value -> change(settings, onChange, next -> next.emptyRows = value));
        this.<PillRow>findViewById(R.id.guide).show(GUIDES, index -> index == settings.guide.ordinal(),
                index -> change(settings, onChange, next -> next.guide = GridSettings.Guide.values()[index]));
        this.<PillRow>findViewById(R.id.ratio).show(RATIOS, index -> index == settings.ratio.ordinal(),
                index -> change(settings, onChange, next -> next.ratio = GridSettings.Ratio.values()[index]));
    }

    private void stepper(int id, int label, int value, int min, int max, java.util.function.IntConsumer onChange) {
        this.<StepperView>findViewById(id).show(getContext().getString(label), value, min, max, onChange);
    }

    private static void change(GridSettings settings, Consumer<GridSettings> onChange, Consumer<GridSettings> edit) {
        GridSettings next = settings.copy();
        edit.accept(next);
        onChange.accept(next);
    }
}
