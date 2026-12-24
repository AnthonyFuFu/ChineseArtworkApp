package com.anthonyfu.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;

import com.anthonyfu.R;
import com.anthonyfu.model.GridSettings;
import com.anthonyfu.ui.Ui;

/** 朱絲十字格裡的大字，用在字典每一列與部首的標題。 */
public class CharacterTileView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String character = "";

    public CharacterTileView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void show(String character) {
        this.character = character;
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int seal = Ui.color(getContext(), R.attr.artSeal);
        float stroke = Ui.dp(this, 1);
        canvas.drawColor(Ui.color(getContext(), R.attr.artSurfaceMuted));
        paint.setStrokeWidth(stroke);
        paint.setColor(Ui.fade(seal, 0.22f));
        GridPainter.guide(canvas, GridSettings.Guide.CROSS, 0, 0, getWidth(), getHeight(), paint);
        paint.setColor(Ui.fade(seal, 0.55f));
        GridPainter.frame(canvas, 0, 0, getWidth(), getHeight(), stroke * 1.5f, paint);
        GridPainter.character(canvas, getContext(), character, getWidth() / 2f, getHeight() / 2f, getWidth() * 0.64f,
                Ui.color(getContext(), R.attr.artInk));
    }
}
