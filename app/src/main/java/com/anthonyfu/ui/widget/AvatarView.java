package com.anthonyfu.ui.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;

import com.anthonyfu.R;
import com.anthonyfu.model.Han;
import com.anthonyfu.model.Member;
import com.anthonyfu.ui.AvatarEncoder;
import com.anthonyfu.ui.Ui;

/** 圓形頭像；沒有圖片時顯示名字首字。 */
public class AvatarView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private Bitmap bitmap;
    private String initial = "";

    public AvatarView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void show(Member member) {
        bitmap = AvatarEncoder.decode(member.avatar);
        initial = Han.first(member.displayName.trim());
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float radius = (getWidth() - getPaddingLeft() - getPaddingRight()) / 2f;
        int seal = Ui.color(getContext(), R.attr.artSeal);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.color(getContext(), R.attr.artSurface));
        if (bitmap != null) {
            BitmapShader shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix matrix = new Matrix();
            matrix.setScale(radius * 2 / bitmap.getWidth(), radius * 2 / bitmap.getHeight());
            matrix.postTranslate(centerX - radius, centerY - radius);
            shader.setLocalMatrix(matrix);
            paint.setShader(shader);
        }
        canvas.drawCircle(centerX, centerY, radius, paint);
        paint.setShader(null);
        if (bitmap == null) {
            GridPainter.character(canvas, getContext(), initial, centerX, centerY, radius * 0.92f, seal);
        }
        float stroke = Ui.dp(this, 1.5f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(Ui.fade(seal, 0.5f));
        canvas.drawCircle(centerX, centerY, radius - stroke / 2, paint);
    }
}
