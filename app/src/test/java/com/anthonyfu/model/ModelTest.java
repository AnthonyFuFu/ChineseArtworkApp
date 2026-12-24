package com.anthonyfu.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class ModelTest {

    @Test
    public void splitsOnlyHanCharacters() {
        assertEquals(Arrays.asList("床", "前", "明", "月", "光"), Han.split("床前 明月光，abc 123！"));
        assertEquals(Arrays.asList("永", "永"), Han.split("永永"));
        assertEquals(Collections.singletonList("𠮷"), Han.split("𠮷か"));
        assertEquals("𠮷", Han.first("𠮷野"));
        assertEquals("", Han.first(""));
    }

    @Test
    public void formatsArticleDate() {
        Article article = new Article();
        article.date = "2023-12-05";
        assertEquals("2023年12月5日", article.formattedDate());
        article.date = "未定";
        assertEquals("未定", article.formattedDate());
    }

    @Test
    public void describesArtworkWithAvailableDetails() {
        Artwork artwork = new Artwork();
        assertEquals("", artwork.details());
        artwork.dimension = "20 × 30 cm";
        artwork.collection = "故宮";
        assertEquals("20 × 30 cm\n故宮藏", artwork.details());
        artwork.medium = "絹本";
        assertEquals("絹本\n故宮藏", artwork.details());
    }

    @Test
    public void joinsPoetAliasesAndPoemLines() {
        Poet poet = new Poet();
        assertEquals("", poet.aliases());
        poet.pseudonymName = "青蓮居士";
        assertEquals("號青蓮居士", poet.aliases());
        poet.courtesyName = "太白";
        assertEquals("字太白，號青蓮居士", poet.aliases());
        Poem poem = new Poem();
        poem.content = "床前明月光，\n疑是地上霜。";
        assertEquals("床前明月光，疑是地上霜。", poem.queryText());
    }

    @Test
    public void looksUpRadicals() {
        Radical.Group group = new Radical.Group();
        group.strokes = 3;
        group.characters = Arrays.asList("江", "池");
        Radical water = new Radical();
        water.radical = "水";
        water.variants = "氵";
        water.groups = Collections.singletonList(group);
        assertSame(water, Radical.containing(Collections.singletonList(water), "江"));
        assertSame(water, Radical.containing(Collections.singletonList(water), "氵"));
        assertNull(Radical.containing(Collections.singletonList(water), "山"));
        assertEquals(2, water.count());
        assertEquals("加 3 畫", group.label());
        assertEquals("四畫", Radical.strokeLabel(4));
        assertEquals("十畫", Radical.strokeLabel(10));
        assertEquals("十七畫", Radical.strokeLabel(17));
    }

    @Test
    public void leavesBlankRowsInLastColumn() {
        GridSettings settings = new GridSettings();
        assertEquals(28, settings.capacity());
        assertEquals(8, settings.filledRows(0));
        assertEquals(4, settings.filledRows(3));
        settings.setRows(2);
        assertEquals(2, settings.emptyRows);
        assertEquals(6, settings.capacity());
    }
}
