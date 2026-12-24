package com.anthonyfu.ui.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;

import androidx.core.content.res.ResourcesCompat;

import com.anthonyfu.R;
import com.anthonyfu.model.GridSettings;

/** 格線、字帖與大字的畫法，字典的字樣與集字格共用。 */
final class GridPainter {
    /** 宣紙與墨色不隨色調改變。 */
    static final int PAPER = 0xfff7f3ea;
    static final int INK = 0xff1d1d1f;

    private static final float[] CROSS = {1 / 2f};
    private static final float[] NINE = {1 / 3f, 2 / 3f};

    private static final Paint GLYPH = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint TEXT = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        // 字帖若是白底，取較深的顏色才會透出紙色與格線
        GLYPH.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DARKEN));
        TEXT.setTextAlign(Paint.Align.CENTER);
    }

    private GridPainter() {
    }

    static void guide(Canvas canvas, GridSettings.Guide style, float x, float y, float width, float height, Paint paint) {
        for (float fraction : style == GridSettings.Guide.CROSS ? CROSS : NINE) {
            canvas.drawLine(x + width * fraction, y, x + width * fraction, y + height, paint);
            canvas.drawLine(x, y + height * fraction, x + width, y + height * fraction, paint);
        }
    }

    /** 畫在內側的框線。 */
    static void frame(Canvas canvas, float x, float y, float width, float height, float stroke, Paint paint) {
        Paint.Style style = paint.getStyle();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        canvas.drawRect(x + stroke / 2, y + stroke / 2, x + width - stroke / 2, y + height - stroke / 2, paint);
        paint.setStyle(style);
    }

    /** 維持長寬比，置中在邊長 size 的方框內。 */
    static void glyph(Canvas canvas, Bitmap bitmap, float centerX, float centerY, float size) {
        float scale = size / Math.max(bitmap.getWidth(), bitmap.getHeight());
        float halfWidth = bitmap.getWidth() * scale / 2;
        float halfHeight = bitmap.getHeight() * scale / 2;
        canvas.drawBitmap(bitmap, null,
                new RectF(centerX - halfWidth, centerY - halfHeight, centerX + halfWidth, centerY + halfHeight), GLYPH);
    }

    static void character(Canvas canvas, Context context, String text, float centerX, float centerY, float size, int color) {
        TEXT.setTypeface(ResourcesCompat.getFont(context, R.font.noto_serif_tc_bold));
        TEXT.setTextSize(size);
        TEXT.setColor(color);
        // 以字身而不是行高置中
        canvas.drawText(text, centerX, centerY + size * 0.38f, TEXT);
    }
}
