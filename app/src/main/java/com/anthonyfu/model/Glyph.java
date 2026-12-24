package com.anthonyfu.model;

/** 某個字的一種字形。 */
public class Glyph {
    public final String character;
    /** 書體，例如「小篆」。 */
    public final String category;
    /** 同一個字之內不重複。 */
    public final String fontName;
    /** 字帖圖片。 */
    public final String imageUrl;

    public Glyph(String character, String category, String fontName, String imageUrl) {
        this.character = character;
        this.category = category;
        this.fontName = fontName;
        this.imageUrl = imageUrl;
    }

    public String label() {
        return character + " " + fontName;
    }
}
