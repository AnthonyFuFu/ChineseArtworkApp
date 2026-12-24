package com.anthonyfu.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** 有詳細頁的文章（最新消息、精選專題）。 */
public class Article {

    public enum Type {
        @SerializedName("event") EVENT("活動", 0xffc56a00, 0xffffb34d),
        @SerializedName("news") NEWS("消息", 0xff0a66d6, 0xff5eaaff),
        @SerializedName("exhibition") EXHIBITION("展覽", 0xff8e3fc0, 0xffd49af5),
        @SerializedName("update") UPDATE("更新", 0xff23863d, 0xff5fd97f);

        public final String label;
        /** 標籤文字色（淺色、暗色調）。 */
        public final int lightColor;
        public final int darkColor;

        Type(String label, int lightColor, int darkColor) {
            this.label = label;
            this.lightColor = lightColor;
            this.darkColor = darkColor;
        }
    }

    public int id;
    public String title;
    @SerializedName("content")
    public String summary;
    public Type type;
    /** ISO 日期，例如 2023-12-15。 */
    public String date;
    public String imageUrl;
    public String linkText;
    /** 內文段落。 */
    public List<String> body;

    /** 顯示用日期，例如 2023年12月15日。 */
    public String formattedDate() {
        String[] parts = date == null ? new String[0] : date.split("-");
        if (parts.length != 3) return date;
        try {
            return Integer.parseInt(parts[0]) + "年" + Integer.parseInt(parts[1]) + "月" + Integer.parseInt(parts[2]) + "日";
        } catch (NumberFormatException e) {
            return date;
        }
    }
}
