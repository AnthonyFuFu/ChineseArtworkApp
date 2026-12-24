package com.anthonyfu.ui;

import android.view.View;

import java.util.function.Consumer;

/** 清單中的一項：用哪個版面、佔多寬，以及怎麼填入內容。 */
public class Row {
    final int layout;
    /** 至少要有的寬度（dp），放得下時會並排；0 為佔滿整列。 */
    final int minWidth;
    final Consumer<View> binder;

    private Row(int layout, int minWidth, Consumer<View> binder) {
        this.layout = layout;
        this.minWidth = minWidth;
        this.binder = binder;
    }

    public static Row full(int layout, Consumer<View> binder) {
        return new Row(layout, 0, binder);
    }

    public static Row cell(int layout, int minWidth, Consumer<View> binder) {
        return new Row(layout, minWidth, binder);
    }
}
