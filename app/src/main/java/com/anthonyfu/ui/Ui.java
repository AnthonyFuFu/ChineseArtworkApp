package com.anthonyfu.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.anthonyfu.R;
import com.anthonyfu.data.ApiClient;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.google.android.material.color.MaterialColors;

/** 畫面共用的小工具。 */
public final class Ui {

    private Ui() {
    }

    /** 目前色調的顏色。 */
    public static int color(Context context, int attribute) {
        return MaterialColors.getColor(context, attribute, 0);
    }

    public static int fade(int color, float alpha) {
        return ColorUtils.setAlphaComponent(color, Math.round(alpha * 255));
    }

    public static int dp(View view, float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, view.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable rounded(int color, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    /** 沒有文字時不佔空間。 */
    public static void text(View parent, int id, CharSequence value) {
        TextView view = parent.findViewById(id);
        view.setText(value);
        view.setVisibility(value == null || value.length() == 0 ? View.GONE : View.VISIBLE);
    }

    /** 後端的圖片；沒有路徑或下載失敗時留白，露出底下的替代畫面。 */
    public static void image(ImageView view, String path) {
        Glide.with(view)
                .load(ApiClient.imageUrl(path))
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(view);
    }

    /** 標籤；疊在圖片上時加一層底色，確保看得清楚。 */
    public static void tag(TextView view, String text, int color, boolean onImage) {
        int surface = fade(color(view.getContext(), R.attr.artSurface), 0.9f);
        view.setText(text);
        view.setTextColor(color);
        view.setBackground(rounded(onImage
                ? ColorUtils.compositeColors(fade(color, 0.08f), surface)
                : fade(color, 0.13f), dp(view, 12)));
        view.setVisibility(text == null ? View.GONE : View.VISIBLE);
    }

    /** 按下鍵盤上的搜尋／完成／送出鍵。 */
    public static void onSubmit(EditText field, Runnable action) {
        field.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_NULL && event != null && event.getAction() != android.view.KeyEvent.ACTION_DOWN) {
                return true;
            }
            action.run();
            return true;
        });
    }

    public static void hideKeyboard(androidx.fragment.app.FragmentActivity activity, View view) {
        view.clearFocus();
        WindowCompat.getInsetsController(activity.getWindow(), view).hide(WindowInsetsCompat.Type.ime());
    }
}
