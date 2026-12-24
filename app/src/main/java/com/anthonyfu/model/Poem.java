package com.anthonyfu.model;

import java.util.regex.Pattern;

/** 一首詩詞。 */
public class Poem {
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\u3000]+");

    public int id;
    public String title;
    /** 一行一聯，詞曲以段落分行。 */
    public String content;
    public String category;

    /** 帶到字典的文字；搜尋列只有一行，去掉換行。 */
    public String queryText() {
        return WHITESPACE.matcher(content).replaceAll("");
    }
}
