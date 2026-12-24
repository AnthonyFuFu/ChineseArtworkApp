package com.anthonyfu.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** 站內搜尋：以關鍵字找藝術家與作品，規則與網站、iOS App 相同。 */
public class SiteSearch {
    /** 以空白分隔的關鍵字，每個都要出現。 */
    private final List<String> terms = new ArrayList<>();

    public SiteSearch(String text) {
        for (String term : normalize(text).split("[\\s\\u3000]+")) {
            if (!term.isEmpty()) terms.add(term);
        }
    }

    public boolean isEmpty() {
        return terms.isEmpty();
    }

    public List<Artist> artists(List<Artist> artists) {
        return matches(artists, artist -> artist.name, artist -> {
            List<String> details = new ArrayList<>(Arrays.asList(artist.era, artist.field, artist.bio));
            details.addAll(artist.works);
            return details;
        });
    }

    public List<Artwork> artworks(List<Artwork> artworks) {
        return matches(artworks, artwork -> artwork.title, artwork -> Arrays.asList(
                artwork.creator, artwork.era, artwork.categoryName, artwork.medium, artwork.collection));
    }

    /** 名稱符合的排在前面。 */
    private <T> List<T> matches(List<T> items, Function<T, String> name, Function<T, List<String>> details) {
        List<T> byName = new ArrayList<>();
        List<T> byDetails = new ArrayList<>();
        if (terms.isEmpty()) return byName;
        for (T item : items) {
            StringBuilder text = new StringBuilder(name.apply(item));
            for (String detail : details.apply(item)) {
                if (detail != null) text.append(' ').append(detail);
            }
            if (contains(name.apply(item))) {
                byName.add(item);
            } else if (contains(text.toString())) {
                byDetails.add(item);
            }
        }
        byName.addAll(byDetails);
        return byName;
    }

    private boolean contains(String text) {
        String normalized = normalize(text);
        for (String term : terms) {
            if (!normalized.contains(term)) return false;
        }
        return true;
    }

    /** 忽略大小寫，並視「台」「臺」為同一個字。 */
    private static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replace('台', '臺');
    }
}
