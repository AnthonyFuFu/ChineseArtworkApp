package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.ContentStore;
import com.anthonyfu.model.Article;
import com.anthonyfu.ui.widget.BannerView;

import java.util.ArrayList;
import java.util.List;

/** 首頁：輪播、最新消息、精選專題。 */
public class HomeFragment extends ListFragment {
    private static final int NEWS_WIDTH = 300;

    public HomeFragment() {
        super(R.layout.fragment_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        watch(App.content().banners);
        watch(App.content().articles);
        watch(App.content().artworks); // 頁尾的分類
    }

    @Override
    List<Row> rows() {
        ContentStore content = App.content();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.full(R.layout.row_banner, view -> view.<BannerView>findViewById(R.id.banner).show(
                content.banners.items(),
                banner -> find(banner.newsId) != null,
                banner -> Rows.openArticle(view.getContext(), find(banner.newsId), R.string.news))));
        rows.add(Rows.head("NEWS", getString(R.string.news)));
        if (content.articles.isReady()) {
            rows.add(Row.full(R.layout.row_news, this::bindNews));
        } else {
            Rows.addState(rows, content.articles);
        }
        rows.add(Rows.head("FEATURED", getString(R.string.featured)));
        for (Article article : content.articles.items()) rows.add(Rows.article(article, R.string.featured));
        rows.add(Rows.footer());
        return rows;
    }

    private void bindNews(View view) {
        LinearLayout cards = view.findViewById(R.id.cards);
        cards.removeAllViews();
        for (Article article : App.content().articles.items()) {
            View card = Rows.inflate(cards, R.layout.card_article);
            Rows.bindArticle(card, article, R.string.news);
            ViewGroup.LayoutParams params = card.getLayoutParams();
            params.width = Ui.dp(view, NEWS_WIDTH);
            cards.addView(card, params);
        }
    }

    private static Article find(int id) {
        for (Article article : App.content().articles.items()) {
            if (article.id == id) return article;
        }
        return null;
    }
}
