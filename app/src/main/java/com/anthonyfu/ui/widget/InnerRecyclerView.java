package com.anthonyfu.ui.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.recyclerview.widget.RecyclerView;

/** 放在另一個直向清單裡、可自己捲動的清單；捲到底時交還外層。 */
public class InnerRecyclerView extends RecyclerView {
    private float lastY;

    public InnerRecyclerView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
        } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float delta = lastY - event.getY();
            if (delta != 0 && getScrollState() == SCROLL_STATE_IDLE && !canScrollVertically(delta > 0 ? 1 : -1)) {
                getParent().requestDisallowInterceptTouchEvent(false);
            }
        }
        lastY = event.getY();
        return super.dispatchTouchEvent(event);
    }
}
