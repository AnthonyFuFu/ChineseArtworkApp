package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.Remote;
import com.anthonyfu.model.Article;

import java.util.ArrayList;
import java.util.List;

/** 文章詳細頁，下方列出其他三篇。 */
public class ArticleActivity extends BaseActivity {
    static final String ARTICLE_ID = "article";
    /** 文章所屬欄位的名稱（字串資源）。 */
    static final String COLLECTION = "collection";
    private static final int OTHERS = 3;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showPage(getIntent().getIntExtra(COLLECTION, R.string.news));
        getLayoutInflater().inflate(R.layout.fragment_list, findViewById(R.id.container));
        RecyclerView list = findViewById(R.id.list);
        RowAdapter adapter = new RowAdapter();
        adapter.attachTo(list);
        Remote<Article> articles = App.content().articles;
        articles.load(); // 系統回收後重新開啟時需要再載入
        articles.state().observe(this, state -> adapter.submit(rows(articles)));
    }

    private List<Row> rows(Remote<Article> articles) {
        int id = getIntent().getIntExtra(ARTICLE_ID, 0);
        int collection = getIntent().getIntExtra(COLLECTION, R.string.news);
        List<Row> rows = new ArrayList<>();
        List<Row> others = new ArrayList<>();
        Rows.addState(rows, articles);
        for (Article article : articles.items()) {
            if (article.id == id) {
                rows.add(Row.full(R.layout.row_article, view -> bind(view, article)));
            } else if (others.size() < OTHERS) {
                others.add(Rows.article(article, collection));
            }
        }
        if (!others.isEmpty()) {
            rows.add(Rows.head("MORE", getString(R.string.others, getString(collection))));
            rows.addAll(others);
        }
        return rows;
    }

    private static void bind(View view, Article article) {
        Rows.bindType(view.findViewById(R.id.tag), article, false);
        Ui.text(view, R.id.date, article.formattedDate());
        Ui.text(view, R.id.title, article.title);
        Ui.text(view, R.id.summary, article.summary);
        Ui.text(view, R.id.body, String.join("\n\n", article.body));
        view.findViewById(R.id.image_card).setVisibility(article.imageUrl == null ? View.GONE : View.VISIBLE);
        Ui.image(view.findViewById(R.id.image), article.imageUrl);
    }
}
