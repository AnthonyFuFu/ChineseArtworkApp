package com.anthonyfu.ui.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.anthonyfu.R;
import com.anthonyfu.model.Glyph;
import com.anthonyfu.model.GridSettings;
import com.anthonyfu.ui.Ui;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomViewTarget;
import com.bumptech.glide.request.transition.Transition;

/** 米字格宣紙上的一個字樣。 */
public class GlyphView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Glyph glyph;
    private Bitmap bitmap;
    private boolean failed;

    public GlyphView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void show(Glyph glyph) {
        if (glyph == this.glyph && bitmap != null) return;
        this.glyph = glyph;
        update(null, false);
        Glide.with(this).asBitmap().load(glyph.imageUrl).into(new CustomViewTarget<GlyphView, Bitmap>(this) {
            @Override
            public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                update(resource, false);
            }

            @Override
            public void onLoadFailed(@Nullable Drawable placeholder) {
                update(null, true);
            }

            @Override
            protected void onResourceCleared(@Nullable Drawable placeholder) {
                update(null, false);
            }
        });
    }

    private void update(Bitmap bitmap, boolean failed) {
        this.bitmap = bitmap;
        this.failed = failed;
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        int seal = Ui.color(getContext(), R.attr.artSeal);
        paint.setColor(GridPainter.PAPER);
        canvas.drawRect(0, 0, width, height, paint);
        paint.setStrokeWidth(Ui.dp(this, 1));
        paint.setColor(Ui.fade(seal, 0.12f));
        canvas.drawLine(0, 0, width, height, paint);
        canvas.drawLine(width, 0, 0, height, paint);
        paint.setColor(Ui.fade(seal, 0.16f));
        GridPainter.guide(canvas, GridSettings.Guide.CROSS, 0, 0, width, height, paint);
        float size = Math.min(width, height) * 0.83f;
        if (bitmap != null) {
            GridPainter.glyph(canvas, bitmap, width / 2f, height / 2f, size);
        } else if (failed) {
            GridPainter.character(canvas, getContext(), glyph.character, width / 2f, height / 2f, size * 0.8f,
                    Ui.fade(GridPainter.INK, 0.2f));
        }
    }
}
