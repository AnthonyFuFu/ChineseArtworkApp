package com.anthonyfu.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.viewpager2.widget.ViewPager2;

import com.anthonyfu.R;
import com.anthonyfu.model.Banner;
import com.anthonyfu.ui.Row;
import com.anthonyfu.ui.RowAdapter;
import com.anthonyfu.ui.Ui;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 首頁輪播：每 7 秒換一頁，手動滑動後重新計時。 */
public class BannerView extends MaterialCardView {
    private static final long INTERVAL_MS = 7000;

    private final RowAdapter adapter = new RowAdapter();
    private final ViewPager2 pager;
    private final LinearLayout dots;
    private final Runnable advance = this::advance;

    public BannerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        pager = new ViewPager2(context);
        pager.setBackground(GlowDrawable.hero(context));
        pager.setAdapter(adapter);
        addView(pager, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        dots = new LinearLayout(context);
        dots.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        params.bottomMargin = Ui.dp(this, 26);
        addView(dots, params);

        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                post(() -> showDots(position)); // 換頁通知可能發生在排版途中
                schedule();
            }
        });
    }

    /** canOpen 為 false 的輪播不顯示按鈕（對應的文章不存在或還沒載入）。 */
    public void show(List<Banner> banners, Predicate<Banner> canOpen, Consumer<Banner> onOpen) {
        List<Row> pages = new ArrayList<>();
        for (Banner banner : banners) {
            pages.add(Row.full(R.layout.page_banner, view -> {
                Ui.text(view, R.id.subtitle, banner.subtitle);
                Ui.text(view, R.id.title, banner.title);
                Ui.text(view, R.id.description, banner.description);
                Ui.image(view.findViewById(R.id.image), banner.imageUrl);
                String button = banner.buttonText == null ? getContext().getString(R.string.learn_more) : banner.buttonText;
                Ui.text(view, R.id.button, canOpen.test(banner) ? getContext().getString(R.string.arrow, button) : null);
                view.findViewById(R.id.button).setOnClickListener(target -> onOpen.accept(banner));
            }));
        }
        adapter.submit(pages);
        showDots(pager.getCurrentItem());
        schedule();
    }

    private void showDots(int current) {
        dots.removeAllViews();
        for (int index = 0; index < adapter.getItemCount(); index++) {
            View dot = new View(getContext());
            dot.setBackground(Ui.rounded(index == current ? 0xffffffff : 0x80ffffff, Ui.dp(this, 4)));
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(Ui.dp(this, index == current ? 22 : 7), Ui.dp(this, 7));
            params.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
            dots.addView(dot, params);
        }
    }

    private void schedule() {
        removeCallbacks(advance);
        // 系統關閉動畫時不自動換頁
        if (isAttachedToWindow() && adapter.getItemCount() > 1 && ValueAnimator.areAnimatorsEnabled()) {
            postDelayed(advance, INTERVAL_MS);
        }
    }

    private void advance() {
        if (isShown() && hasWindowFocus() && pager.getScrollState() == ViewPager2.SCROLL_STATE_IDLE) {
            pager.setCurrentItem((pager.getCurrentItem() + 1) % adapter.getItemCount());
        }
        schedule();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        schedule();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(advance);
        super.onDetachedFromWindow();
    }
}
