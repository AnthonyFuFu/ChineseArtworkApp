package com.anthonyfu.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.anthonyfu.model.Glyph;

import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class CharacterStoreTest {
    @Rule
    public final InstantTaskExecutorRule rule = new InstantTaskExecutorRule();

    private final List<String> requests = new ArrayList<>();
    private final List<Runnable> failures = new ArrayList<>();
    private boolean offline;

    private final CharacterStore store = new CharacterStore(this::fetch);

    /** 每個字回傳小篆與金文各一種；「缺」沒有收錄。 */
    private void fetch(String characters, Consumer<List<CharacterStore.Entry>> onSuccess, Runnable onFailure) {
        requests.add(characters);
        if (offline) {
            failures.add(onFailure);
            return;
        }
        List<CharacterStore.Entry> entries = new ArrayList<>();
        characters.codePoints().mapToObj(code -> new String(Character.toChars(code))).forEach(character -> {
            if (character.equals("缺")) return;
            CharacterStore.Entry entry = new CharacterStore.Entry();
            entry.character = character;
            entry.fonts = new ArrayList<>();
            for (String category : new String[]{"小篆", "金文"}) {
                CharacterStore.Entry.Font font = new CharacterStore.Entry.Font();
                font.category = category;
                font.fontName = category + " 1";
                font.imageUrl = "/upload/" + character + ".png";
                entry.fonts.add(font);
            }
            entries.add(entry);
        });
        onSuccess.accept(entries);
    }

    @Test
    public void loadsEachCharacterOnce() {
        store.setQuery("永，永缺");
        assertEquals(Collections.singletonList("永缺"), requests);
        assertTrue(store.isReady());
        assertEquals(2, store.glyphsAt(0).size());
        assertTrue(store.glyphsAt(2).isEmpty());
        store.setQuery("永字");
        assertEquals("字", requests.get(1));
    }

    @Test
    public void splitsLongTextIntoBatches() {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < 301; index++) text.appendCodePoint(0x4e00 + index);
        store.setQuery(text.toString());
        assertEquals(2, requests.size());
        assertEquals(1, requests.get(1).length());
        assertTrue(store.isReady());
    }

    @Test
    public void keepsSelectionOnlyForSamePositionAndCharacter() {
        store.setQuery("永永");
        Glyph glyph = store.glyphsAt(1).get(0);
        store.select(1, glyph);
        assertNull(store.selections().getValue().get(0));
        store.setQuery("字永");
        assertSame(glyph, store.selections().getValue().get(1));
        store.setQuery("永字");
        assertNull(store.selections().getValue().get(0));
        assertNull(store.selections().getValue().get(1));
    }

    @Test
    public void filtersByCategory() {
        store.setQuery("永");
        store.toggleCategory("金文");
        assertEquals(1, store.glyphsAt(0).size());
        store.toggleCategory("金文");
        assertEquals(2, store.glyphsAt(0).size());
    }

    @Test
    public void retriesAfterFailureAndIgnoresStaleOnes() {
        offline = true;
        store.setQuery("永");
        store.setQuery("字");
        failures.get(0).run();
        assertFalse(store.hasFailed());
        failures.get(1).run();
        assertTrue(store.hasFailed());
        offline = false;
        store.loadGlyphs();
        assertFalse(store.hasFailed());
        assertTrue(store.isReady());
    }

    @Test
    public void editsPickedCharacters() {
        store.setQuery("天，地");
        store.append("玄");
        assertEquals("天地玄", store.query().getValue());
        store.removeAt(1);
        assertEquals("天玄", store.query().getValue());
        store.clear();
        assertTrue(store.characters().isEmpty());
    }

    @Test
    public void encodesImagePaths() {
        assertEquals("/upload/%E6%B0%B8_1%20a.png", ApiClient.encode("/upload/永_1 a.png"));
        assertEquals("%F0%A0%AE%B7%3F%26", ApiClient.encode("𠮷?&"));
    }
}
