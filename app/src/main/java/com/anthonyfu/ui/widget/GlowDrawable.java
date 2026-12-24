package com.anthonyfu.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import com.anthonyfu.R;
import com.anthonyfu.ui.Ui;

/** 底色加上幾處橢圓光暈；整頁的宣紙與深色橫幅共用。 */
public class GlowDrawable extends Drawable {

    /** 一處光暈：中心最濃，到邊緣淡出。位置與半徑都是相對於畫面的比例。 */
    private static class Glow {
        final int color;
        final float x;
        final float y;
        final float radiusX;
        final float radiusY;

        Glow(int color, float alpha, float x, float y, float radiusX, float radiusY) {
            this.color = ColorUtils.setAlphaComponent(color, Math.round(alpha * 255));
            this.x = x;
            this.y = y;
            this.radiusX = radiusX;
            this.radiusY = radiusY;
        }
    }

    private final int from;
    private final int to;
    private final Glow[] glows;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader[] shaders;

    private GlowDrawable(int from, int to, Glow... glows) {
        this.from = from;
        this.to = to;
        this.glows = glows;
        shaders = new Shader[glows.length + 1];
    }

    /** 整頁背景：宣紙加三處光暈。 */
    public static GlowDrawable paper(Context context) {
        int paper = Ui.color(context, R.attr.artPaper);
        return new GlowDrawable(paper, paper,
                new Glow(Ui.color(context, R.attr.artSeal), 0.15f, 0.08f, -0.06f, 1.2f, 0.42f),
                new Glow(Ui.color(context, R.attr.artGlow2), 0.12f, 1f, 0.12f, 1f, 0.4f),
                new Glow(Ui.color(context, R.attr.artGlow3), 0.1f, 0.7f, 1.1f, 1.3f, 0.47f));
    }

    /** 橫幅背景：深色漸層，右上與左下各一處光暈。 */
    public static GlowDrawable hero(Context context) {
        return new GlowDrawable(Ui.color(context, R.attr.artHeroFrom), Ui.color(context, R.attr.artHeroTo),
                new Glow(Ui.color(context, R.attr.artHeroGlow2), 0.6f, 0.1f, 0.9f, 0.49f, 0.63f),
                new Glow(Ui.color(context, R.attr.artHeroGlow1), 0.55f, 0.8f, 0.2f, 0.42f, 0.56f));
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
        if (bounds.isEmpty()) return;
        shaders[0] = new LinearGradient(
                bounds.left, bounds.top, bounds.right, bounds.bottom, from, to, Shader.TileMode.CLAMP);
        for (int index = 0; index < glows.length; index++) {
            Glow glow = glows[index];
            Shader shader = new RadialGradient(
                    0, 0, 1, glow.color, ColorUtils.setAlphaComponent(glow.color, 0), Shader.TileMode.CLAMP);
            Matrix matrix = new Matrix();
            matrix.setScale(glow.radiusX * bounds.width(), glow.radiusY * bounds.height());
            matrix.postTranslate(bounds.left + glow.x * bounds.width(), bounds.top + glow.y * bounds.height());
            shader.setLocalMatrix(matrix);
            shaders[index + 1] = shader;
        }
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (shaders[0] == null) return;
        for (Shader shader : shaders) {
            paint.setShader(shader);
            canvas.drawRect(getBounds(), paint);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filter) {
        paint.setColorFilter(filter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
