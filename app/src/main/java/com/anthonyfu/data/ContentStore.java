package com.anthonyfu.data;

import com.anthonyfu.model.Article;
import com.anthonyfu.model.Artist;
import com.anthonyfu.model.Artwork;
import com.anthonyfu.model.Banner;
import com.anthonyfu.model.Dynasty;
import com.anthonyfu.model.Radical;
import com.google.gson.reflect.TypeToken;

import java.util.LinkedHashMap;
import java.util.Map;

/** 從後端載入的內容，各頁共用。 */
public class ContentStore {
    public final Remote<Article> articles = new Remote<>("news", new TypeToken<>() {
    });
    public final Remote<Banner> banners = new Remote<>("news/banners", new TypeToken<>() {
    });
    public final Remote<Artist> artists = new Remote<>("famousArtist", new TypeToken<>() {
    });
    public final Remote<Artwork> artworks = new Remote<>("famousArtwork", new TypeToken<>() {
    });
    public final Remote<Dynasty> dynasties = new Remote<>("poetry", new TypeToken<>() {
    });
    /** 字典收錄的書體。 */
    public final Remote<String> scriptStyles = new Remote<>("dictionary/styles", new TypeToken<>() {
    });
    public final Remote<Radical> radicals = new Remote<>("dictionary/radicals", new TypeToken<>() {
    });

    /** 有作品的分類（代碼 → 名稱），順序依作品出現的先後。 */
    public Map<String, String> artworkCategories() {
        Map<String, String> categories = new LinkedHashMap<>();
        for (Artwork artwork : artworks.items()) categories.putIfAbsent(artwork.categoryCode, artwork.categoryName);
        return categories;
    }
}
