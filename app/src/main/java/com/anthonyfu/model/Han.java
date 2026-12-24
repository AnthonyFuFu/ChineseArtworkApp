package com.anthonyfu.model;

import java.util.ArrayList;
import java.util.List;

/** 漢字處理。 */
public final class Han {

    private Han() {
    }

    /** 取出文字中的漢字，保留順序與重複；標點、空白與其他文字略過。 */
    public static List<String> split(String text) {
        List<String> characters = new ArrayList<>();
        text.codePoints()
                .filter(code -> Character.UnicodeScript.of(code) == Character.UnicodeScript.HAN)
                .forEach(code -> characters.add(new String(Character.toChars(code))));
        return characters;
    }

    /** 文字的第一個字；罕用字佔兩個 char，不能直接用 charAt。 */
    public static String first(String text) {
        return text == null || text.isEmpty() ? "" : text.substring(0, text.offsetByCodePoints(0, 1));
    }
}
