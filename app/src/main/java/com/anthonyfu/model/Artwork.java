package com.anthonyfu.model;

import com.google.gson.annotations.SerializedName;

/** 藝術品。 */
public class Artwork {
    public int id;
    public String title;
    /** 分類代碼，用於篩選與封面配色。 */
    @SerializedName("category")
    public String categoryCode;
    public String categoryName;
    /** 作者或窯口。 */
    public String creator;
    public String era;
    public String medium;
    public String dimension;
    public String collection;
    public String imageUrl;

    /** 媒材（沒有時用尺寸）與典藏地，各佔一行。 */
    public String details() {
        String first = medium != null ? medium : dimension;
        if (collection == null) return first == null ? "" : first;
        return (first == null ? "" : first + "\n") + collection + "藏";
    }
}
