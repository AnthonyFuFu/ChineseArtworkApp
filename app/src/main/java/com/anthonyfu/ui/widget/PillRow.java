package com.anthonyfu.ui.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.anthonyfu.R;
import com.anthonyfu.ui.Ui;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

/** 一排膠囊形的選項，放不下時可橫向捲動。 */
public class PillRow extends HorizontalScrollView {
    private final LinearLayout row;
    private final boolean seal;
    private final boolean brush;
    private final boolean fill;

    public PillRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        TypedArray values = context.obtainStyledAttributes(attrs, R.styleable.PillRow);
        seal = values.getBoolean(R.styleable.PillRow_pillSeal, false);
        brush = values.getBoolean(R.styleable.PillRow_pillBrush, false);
        fill = values.getBoolean(R.styleable.PillRow_pillFill, false);
        values.recycle();
        setHorizontalScrollBarEnabled(false);
        setFillViewport(fill);
        row = new LinearLayout(context);
        addView(row, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** 選項相同時沿用既有的元件，捲動位置不變。 */
    public void show(List<String> labels, IntPredicate active, IntConsumer onTap) {
        while (row.getChildCount() > labels.size()) row.removeViewAt(row.getChildCount() - 1);
        while (row.getChildCount() < labels.size()) row.addView(createPill());
        View selected = null;
        for (int index = 0; index < labels.size(); index++) {
            TextView pill = (TextView) row.getChildAt(index);
            int position = index;
            boolean isActive = active.test(index);
            pill.setText(labels.get(index));
            pill.setSelected(isActive);
            pill.setTextColor(Ui.color(getContext(),
                    !isActive ? R.attr.artInk2 : seal ? R.attr.artOnSeal : fill ? R.attr.artSeal : R.attr.artInk));
            pill.setBackground(isActive ? activeBackground() : null);
            pill.setOnClickListener(view -> onTap.accept(position));
            if (isActive) selected = pill;
        }
        View target = selected;
        if (target != null && !fill) post(() -> reveal(target));
    }

    private TextView createPill() {
        TextView pill = new TextView(getContext());
        pill.setGravity(Gravity.CENTER);
        pill.setMaxLines(1);
        pill.setMinHeight(Ui.dp(this, 40));
        pill.setMinWidth(Ui.dp(this, 40));
        int padding = Ui.dp(this, fill ? 4 : 13);
        pill.setPadding(padding, 0, padding, 0);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, brush ? 16 : 14);
        pill.setTypeface(brush
                ? ResourcesCompat.getFont(getContext(), R.font.noto_serif_tc_bold)
                : Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pill.setLayoutParams(fill
                ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1)
                : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return pill;
    }

    private GradientDrawable activeBackground() {
        return Ui.rounded(Ui.color(getContext(), seal ? R.attr.artSeal : R.attr.artSurface), Ui.dp(this, 20));
    }

    /** 選到的項目不在畫面內時捲到中間。 */
    private void reveal(View pill) {
        if (pill.getLeft() < getScrollX() || pill.getRight() > getScrollX() + getWidth()) {
            smoothScrollTo(pill.getLeft() - (getWidth() - pill.getWidth()) / 2, 0);
        }
    }
}
