package com.anthonyfu.ui.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.OverScroller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.anthonyfu.R;
import com.anthonyfu.model.Glyph;
import com.anthonyfu.model.GridSettings;
import com.anthonyfu.ui.Ui;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 宣紙上的朱絲格：直書由右至左，雙指縮放、單指拖曳。 */
public class PoemGridView extends View {
    private static final float MIN_SCALE = 0.5f;
    private static final float MAX_SCALE = 3f;

    /** 一張字帖；下載失敗時以淡墨的字代替。 */
    private class Sample extends CustomTarget<Bitmap> {
        Bitmap bitmap;
        boolean failed;

        @Override
        public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
            bitmap = resource;
            invalidate();
        }

        @Override
        public void onLoadFailed(@Nullable Drawable placeholder) {
            failed = true;
            invalidate();
        }

        @Override
        public void onLoadCleared(@Nullable Drawable placeholder) {
            bitmap = null;
        }
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RequestManager images;
    private final Map<String, Sample> samples = new HashMap<>();
    private final OverScroller scroller;
    private final GestureDetector drags;
    private final ScaleGestureDetector pinches;

    private List<Glyph> glyphs = Collections.emptyList();
    private GridSettings settings = new GridSettings();
    private float scale = 1;
    /** 距離右上角的捲動量；直書從右上角開始讀。 */
    private float fromRight;
    private float fromTop;

    public PoemGridView(Context context, AttributeSet attrs) {
        super(context, attrs);
        images = Glide.with(context);
        scroller = new OverScroller(context);
        drags = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(@NonNull MotionEvent event) {
                scroller.forceFinished(true);
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent start, @NonNull MotionEvent event, float distanceX, float distanceY) {
                moveTo(fromRight - distanceX, fromTop + distanceY);
                return true;
            }

            @Override
            public boolean onFling(MotionEvent start, @NonNull MotionEvent event, float velocityX, float velocityY) {
                scroller.fling((int) fromRight, (int) fromTop, (int) velocityX, (int) -velocityY,
                        0, (int) maxFromRight(), 0, (int) maxFromTop());
                postInvalidateOnAnimation();
                return true;
            }
        });
        pinches = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                float next = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale * detector.getScaleFactor()));
                float change = next / scale;
                scale = next;
                // 以兩指中心為基準縮放
                float focusRight = getWidth() - detector.getFocusX();
                float focusTop = detector.getFocusY();
                moveTo((fromRight + focusRight) * change - focusRight, (fromTop + focusTop) * change - focusTop);
                return true;
            }
        });
    }

    /** 各格要顯示的字形，索引即書寫順序；還沒選的為 null。 */
    public void show(List<Glyph> glyphs, GridSettings settings) {
        this.glyphs = glyphs;
        this.settings = settings;
        loadSamples();
        int filled = 0;
        for (Glyph glyph : glyphs) {
            if (glyph != null) filled++;
        }
        setContentDescription(getContext().getString(R.string.grid_filled, filled));
        moveTo(fromRight, fromTop);
    }

    private void loadSamples() {
        Set<String> needed = new HashSet<>();
        for (Glyph glyph : glyphs.subList(0, Math.min(glyphs.size(), settings.capacity()))) {
            if (glyph != null) needed.add(glyph.imageUrl);
        }
        for (Iterator<Map.Entry<String, Sample>> iterator = samples.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<String, Sample> entry = iterator.next();
            if (needed.contains(entry.getKey())) continue;
            iterator.remove();
            images.clear(entry.getValue());
        }
        for (String url : needed) {
            if (samples.containsKey(url)) continue;
            Sample sample = new Sample();
            samples.put(url, sample);
            images.asBitmap().load(url).into(sample);
        }
    }

    private float cellWidth() {
        return Ui.dp(this, 60) * scale;
    }

    private float cellHeight() {
        return cellWidth() * settings.ratio.height;
    }

    /** 紙張外圍的留白。 */
    private float margin() {
        return Ui.dp(this, 16);
    }

    /** 紙張邊緣到格子的距離。 */
    private float border() {
        return Ui.dp(this, 12);
    }

    private float sheetWidth() {
        return cellWidth() * settings.columns + border() * 2;
    }

    private float sheetHeight() {
        return cellHeight() * settings.rows + border() * 2;
    }

    private float maxFromRight() {
        return Math.max(0, sheetWidth() + margin() * 2 - getWidth());
    }

    private float maxFromTop() {
        return Math.max(0, sheetHeight() + margin() * 2 - getHeight());
    }

    private void moveTo(float right, float top) {
        fromRight = Math.max(0, Math.min(maxFromRight(), right));
        fromTop = Math.max(0, Math.min(maxFromTop(), top));
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        moveTo(fromRight, fromTop);
    }

    @Override
    public void computeScroll() {
        if (scroller.computeScrollOffset()) moveTo(scroller.getCurrX(), scroller.getCurrY());
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // 在格子上拖曳時移動的是格子，不是整個面板
        getParent().requestDisallowInterceptTouchEvent(true);
        pinches.onTouchEvent(event);
        if (!pinches.isInProgress()) drags.onTouchEvent(event);
        if (event.getActionMasked() == MotionEvent.ACTION_UP) performClick();
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        // 比畫面窄時置中，否則從右上角算起
        float spare = Math.max(0, getWidth() - sheetWidth() - margin() * 2) / 2;
        float right = getWidth() - margin() - spare + fromRight;
        float top = margin() - fromTop;
        paint.setColor(0xfffbf8f1);
        canvas.drawRect(right - sheetWidth(), top, right, top + sheetHeight(), paint);

        int seal = Ui.color(getContext(), R.attr.artSeal);
        int line = Ui.fade(seal, 0.55f);
        int guide = Ui.fade(seal, 0.16f);
        float stroke = Ui.dp(this, 1);
        float width = cellWidth();
        float height = cellHeight();
        for (int column = 0; column < settings.columns; column++) {
            float x = right - border() - width * (column + 1);
            if (x > getWidth() || x + width < 0) continue;
            int filled = settings.filledRows(column);
            for (int row = 0; row < filled; row++) {
                float y = top + border() + height * row;
                if (y > getHeight() || y + height < 0) continue;
                paint.setStrokeWidth(stroke);
                paint.setColor(guide);
                GridPainter.guide(canvas, settings.guide, x, y, width, height, paint);
                drawGlyph(canvas, column * settings.rows + row, x + width / 2, y + height / 2, width * 0.9f);
                paint.setColor(line);
                GridPainter.frame(canvas, x, y, width + stroke, height + stroke, stroke, paint);
            }
            if (filled < settings.rows) {
                paint.setColor(line);
                GridPainter.frame(canvas, x, top + border() + height * filled, width + stroke,
                        height * (settings.rows - filled) + stroke, stroke, paint);
            }
        }
    }

    private void drawGlyph(Canvas canvas, int index, float centerX, float centerY, float size) {
        Glyph glyph = index < glyphs.size() ? glyphs.get(index) : null;
        Sample sample = glyph == null ? null : samples.get(glyph.imageUrl);
        if (sample == null) return;
        if (sample.bitmap != null) {
            GridPainter.glyph(canvas, sample.bitmap, centerX, centerY, size);
        } else if (sample.failed) {
            GridPainter.character(canvas, getContext(), glyph.character, centerX, centerY, size * 0.8f,
                    Ui.fade(GridPainter.INK, 0.2f));
        }
    }

    // 旋轉畫面或更換色調後保留縮放與位置

    @Override
    protected Parcelable onSaveInstanceState() {
        Bundle state = new Bundle();
        state.putParcelable("view", super.onSaveInstanceState());
        state.putFloat("scale", scale);
        state.putFloat("right", fromRight);
        state.putFloat("top", fromTop);
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable saved) {
        Bundle state = (Bundle) saved;
        super.onRestoreInstanceState(state.getParcelable("view"));
        scale = state.getFloat("scale");
        fromRight = state.getFloat("right");
        fromTop = state.getFloat("top");
    }
}
