package com.anthonyfu.ui.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatImageView;

import com.anthonyfu.R;

/** 高度依寬度按比例決定的圖片。 */
public class RatioImageView extends AppCompatImageView {
    private final float ratio;

    public RatioImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        TypedArray values = context.obtainStyledAttributes(attrs, R.styleable.RatioImageView);
        ratio = values.getFloat(R.styleable.RatioImageView_ratio, 1);
        values.recycle();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(width, Math.round(width * ratio));
    }
}
