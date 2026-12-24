package com.anthonyfu.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class SiteSearchTest {
    private final List<Artist> artists = Arrays.asList(
            artist("黃庭堅", "北宋", "師從蘇軾"), artist("蘇軾", "北宋", null), artist("臺靜農", "近現代", "Calligraphy"));

    private static Artist artist(String name, String era, String bio) {
        Artist artist = new Artist();
        artist.name = name;
        artist.era = era;
        artist.bio = bio;
        artist.works = Collections.emptyList();
        return artist;
    }

    private List<String> search(String text) {
        return new SiteSearch(text).artists(artists).stream().map(artist -> artist.name).collect(Collectors.toList());
    }

    @Test
    public void putsNameMatchesFirst() {
        assertEquals(Arrays.asList("蘇軾", "黃庭堅"), search("蘇軾"));
    }

    @Test
    public void requiresEveryTerm() {
        assertEquals(Collections.singletonList("黃庭堅"), search("北宋　黃"));
        assertTrue(search("北宋 齊白石").isEmpty());
    }

    @Test
    public void ignoresCaseAndTaiVariants() {
        assertEquals(Collections.singletonList("臺靜農"), search("台靜農"));
        assertEquals(Collections.singletonList("臺靜農"), search("calligraphy"));
    }

    @Test
    public void blankTextFindsNothing() {
        assertTrue(new SiteSearch("  ").isEmpty());
        assertTrue(search("  ").isEmpty());
    }

    @Test
    public void searchesArtworkCollection() {
        Artwork artwork = new Artwork();
        artwork.title = "早春圖";
        artwork.collection = "國立故宮博物院";
        assertEquals(1, new SiteSearch("故宮 早春").artworks(Collections.singletonList(artwork)).size());
    }
}
