package com.anthonyfu.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.Remote;
import com.anthonyfu.data.Router;
import com.anthonyfu.model.Article;
import com.anthonyfu.model.Artist;
import com.anthonyfu.model.Artwork;
import com.anthonyfu.model.Han;
import com.anthonyfu.model.Tone;
import com.anthonyfu.ui.widget.GlowDrawable;
import com.anthonyfu.ui.widget.PillRow;

import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

/** 多個畫面共用的清單項目。 */
final class Rows {
    private static final int ARTICLE_WIDTH = 280;
    private static final int ARTIST_WIDTH = 320;
    private static final int ARTWORK_WIDTH = 260;

    private Rows() {
    }

    static Row hero(int subtitle, int title, int description, int glyph) {
        return Row.full(R.layout.row_hero, view -> {
            view.<TextView>findViewById(R.id.subtitle).setText(subtitle);
            view.<TextView>findViewById(R.id.title).setText(title);
            view.<TextView>findViewById(R.id.description).setText(description);
            view.<TextView>findViewById(R.id.glyph).setText(glyph);
            view.findViewById(R.id.panel).setBackground(GlowDrawable.hero(view.getContext()));
        });
    }

    static Row head(String eyebrow, String title) {
        return Row.full(R.layout.row_head, view -> {
            Ui.text(view, R.id.eyebrow, view.getContext().getString(R.string.eyebrow, eyebrow));
            Ui.text(view, R.id.title, title);
        });
    }

    static Row pills(List<String> labels, IntPredicate active, IntConsumer onTap) {
        return Row.full(R.layout.row_pills, view -> view.<PillRow>findViewById(R.id.pills).show(labels, active, onTap));
    }

    static Row pageTitle(int title, int description) {
        return Row.full(R.layout.row_page_title, view -> bindPageTitle(view, title, description));
    }

    static void bindPageTitle(View view, int title, int description) {
        view.<TextView>findViewById(R.id.title).setText(title);
        view.<TextView>findViewById(R.id.description).setText(description);
        Ui.text(view, R.id.count, null);
    }

    static Row message(CharSequence text, int colorAttribute) {
        return Row.full(R.layout.row_message, view -> {
            Ui.text(view, R.id.text, text);
            view.<TextView>findViewById(R.id.text).setTextColor(Ui.color(view.getContext(), colorAttribute));
        });
    }

    /** 載入中或載入失敗；已載入時不加入清單。 */
    static void addState(List<Row> rows, Remote<?> remote) {
        if (!remote.isReady()) rows.add(state(remote.hasFailed(), remote::load));
    }

    static Row state(boolean failed, Runnable retry) {
        return Row.full(R.layout.row_state, view -> {
            view.findViewById(R.id.progress).setVisibility(failed ? View.GONE : View.VISIBLE);
            view.findViewById(R.id.retry).setVisibility(failed ? View.VISIBLE : View.GONE);
            view.findViewById(R.id.retry).setOnClickListener(button -> retry.run());
            view.<TextView>findViewById(R.id.text).setText(failed ? R.string.load_failed : R.string.loading);
        });
    }

    // 卡片

    /** collection 為文章所屬的欄位名稱，例如「最新消息」。 */
    static Row article(Article article, int collection) {
        return Row.cell(R.layout.card_article, ARTICLE_WIDTH, view -> bindArticle(view, article, collection));
    }

    static void bindArticle(View view, Article article, int collection) {
        Context context = view.getContext();
        bindType(view.findViewById(R.id.tag), article, true);
        view.findViewById(R.id.image).setVisibility(article.imageUrl == null ? View.GONE : View.VISIBLE);
        Ui.image(view.findViewById(R.id.image), article.imageUrl);
        Ui.text(view, R.id.date, article.formattedDate());
        Ui.text(view, R.id.title, article.title);
        Ui.text(view, R.id.summary, article.summary);
        Ui.text(view, R.id.link, context.getString(R.string.arrow,
                article.linkText == null ? context.getString(R.string.read_more) : article.linkText));
        view.setOnClickListener(card -> openArticle(context, article, collection));
    }

    static void bindType(TextView tag, Article article, boolean onImage) {
        boolean dark = App.preferences().tone() == Tone.DARK;
        if (article.type == null) {
            tag.setVisibility(View.GONE);
        } else {
            Ui.tag(tag, article.type.label, dark ? article.type.darkColor : article.type.lightColor, onImage);
        }
    }

    static void openArticle(Context context, Article article, int collection) {
        context.startActivity(new Intent(context, ArticleActivity.class)
                .putExtra(ArticleActivity.ARTICLE_ID, article.id)
                .putExtra(ArticleActivity.COLLECTION, collection));
    }

    static Row artist(Artist artist) {
        return Row.cell(R.layout.card_artist, ARTIST_WIDTH, view -> {
            Context context = view.getContext();
            view.findViewById(R.id.portrait).setBackground(portrait(context, artist.period));
            Ui.text(view, R.id.surname, Han.first(artist.name));
            Ui.image(view.findViewById(R.id.image), artist.imageUrl);
            Ui.text(view, R.id.era, artist.era);
            Ui.text(view, R.id.name, artist.name);
            Ui.text(view, R.id.field, artist.field);
            Ui.text(view, R.id.bio, artist.bio);
            Ui.text(view, R.id.works, artist.works.isEmpty() ? null
                    : context.getString(R.string.works, "《" + String.join("》《", artist.works) + "》"));
        });
    }

    private static GradientDrawable portrait(Context context, Artist.Period period) {
        int[] colors;
        if (period == Artist.Period.CONTEMPORARY) {
            colors = new int[]{0xff3f7f6e, 0xff23493f};
        } else if (period == Artist.Period.MODERN) {
            int glow = Ui.color(context, R.attr.artHeroGlow2);
            colors = new int[]{glow, ColorUtils.blendARGB(glow, 0xff000000, 0.32f)};
        } else {
            colors = new int[]{Ui.color(context, R.attr.artHeroFrom), Ui.color(context, R.attr.artHeroTo)};
        }
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
    }

    static Row artwork(Artwork artwork) {
        return Row.cell(R.layout.card_artwork, ARTWORK_WIDTH, view -> {
            view.findViewById(R.id.cover).setBackground(
                    new GradientDrawable(GradientDrawable.Orientation.TL_BR, coverColors(artwork.categoryCode)));
            Ui.image(view.findViewById(R.id.image), artwork.imageUrl);
            // 題簽在圖片底下，沒有圖片或下載失敗時才看得到
            Ui.text(view, R.id.slip, vertical(artwork.title));
            Ui.tag(view.findViewById(R.id.tag), artwork.categoryName, Ui.color(view.getContext(), R.attr.artInk), true);
            Ui.text(view, R.id.era, artwork.era);
            Ui.text(view, R.id.title, artwork.title);
            Ui.text(view, R.id.creator, artwork.creator);
            Ui.text(view, R.id.details, artwork.details());
        });
    }

    private static int[] coverColors(String category) {
        switch (category) {
            case "calligraphy": // 墨
                return new int[]{0xff3a332d, 0xff171310};
            case "seal": // 朱砂
                return new int[]{0xffa5402f, 0xff6b2219};
            case "ceramics": // 青瓷
                return new int[]{0xff9dbbb0, 0xff5f877a};
            case "sculpture": // 木
                return new int[]{0xffb98f4d, 0xff7a5826};
            default: // 繪畫：黛
                return new int[]{0xff4a5560, 0xff232a31};
        }
    }

    /** 一字一行的直書。 */
    private static String vertical(String title) {
        StringBuilder text = new StringBuilder();
        title.codePoints().forEach(code -> text.append(text.length() == 0 ? "" : "\n").appendCodePoint(code));
        return text.toString();
    }

    // 頁尾

    static Row footer() {
        return Row.full(R.layout.row_footer, view -> {
            Router router = App.router();
            LinearLayout artworks = view.findViewById(R.id.artwork_links);
            artworks.removeAllViews();
            addTitle(artworks, R.string.explore);
            addLink(artworks, R.string.artworks_hero_tag, () -> router.showArtworks(null));
            for (Map.Entry<String, String> category : App.content().artworkCategories().entrySet()) {
                addLink(artworks, category.getValue(), () -> router.showArtworks(category.getKey()));
            }
            LinearLayout artists = view.findViewById(R.id.artist_links);
            artists.removeAllViews();
            addTitle(artists, R.string.about_artists);
            addLink(artists, R.string.artists_hero_tag, () -> router.showArtists(null));
            for (Artist.Period period : Artist.Period.values()) {
                addLink(artists, view.getContext().getString(R.string.period_artists, period.label),
                        () -> router.showArtists(period));
            }
            addLink(artists, R.string.dictionary_link, () -> router.showDictionary(Router.Section.CHARACTERS));
            addLink(artists, R.string.poetry_link, () -> router.showDictionary(Router.Section.POETRY));
        });
    }

    private static void addTitle(LinearLayout column, int text) {
        TextView view = new TextView(column.getContext(), null, 0, R.style.Text_Link);
        view.setText(text);
        view.setTextColor(Ui.color(column.getContext(), R.attr.artInk));
        column.addView(view);
    }

    private static void addLink(LinearLayout column, int text, Runnable action) {
        addLink(column, column.getContext().getString(text), action);
    }

    private static void addLink(LinearLayout column, String text, Runnable action) {
        TextView view = new TextView(column.getContext(), null, 0, R.style.Text_Body);
        view.setText(text);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setMinHeight(Ui.dp(column, 40));
        view.setOnClickListener(link -> action.run());
        column.addView(view, new LinearLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
    }

    // 空白時的提示

    /** 標題、說明與可以直接點的例子。 */
    static Row prompt(String title, int description, List<String> examples, java.util.function.Consumer<String> onExample,
                      Map<Integer, Runnable> shortcuts) {
        return Row.full(R.layout.row_prompt, view -> {
            Context context = view.getContext();
            Ui.text(view, R.id.title, title);
            view.<TextView>findViewById(R.id.description).setText(description);
            LinearLayout exampleRow = view.findViewById(R.id.examples);
            exampleRow.removeAllViews();
            for (String example : examples) {
                TextView chip = new TextView(context, null, 0, R.style.Text_Brush);
                chip.setText(example);
                chip.setTextSize(16);
                chip.setGravity(Gravity.CENTER);
                chip.setMinHeight(Ui.dp(view, 46));
                chip.setPadding(Ui.dp(view, 15), 0, Ui.dp(view, 15), 0);
                GradientDrawable background = Ui.rounded(Ui.color(context, R.attr.artSurface), Ui.dp(view, 23));
                background.setStroke(Ui.dp(view, 1), Ui.color(context, R.attr.artHairline));
                chip.setBackground(background);
                chip.setOnClickListener(target -> onExample.accept(example));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(Ui.dp(view, 5), 0, Ui.dp(view, 5), 0);
                exampleRow.addView(chip, params);
            }
            LinearLayout shortcutColumn = view.findViewById(R.id.shortcuts);
            shortcutColumn.removeAllViews();
            shortcuts.forEach((text, action) -> {
                TextView link = new TextView(context, null, 0, R.style.Text_Link);
                link.setText(context.getString(R.string.arrow, context.getString(text)));
                link.setGravity(Gravity.CENTER);
                link.setMinHeight(Ui.dp(view, 48));
                link.setOnClickListener(target -> action.run());
                shortcutColumn.addView(link);
            });
        });
    }

    static View inflate(LinearLayout parent, int layout) {
        return LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
    }
}
