package com.anthonyfu.model;

import com.anthonyfu.R;

/** 整個 App 的色調；色票在 themes.xml。 */
public enum Tone {
    LIGHT("橘色調", "朱砂", R.style.Theme_ChineseArtwork),
    WHITE("白色調", "素白", R.style.Theme_ChineseArtwork_White),
    BLUE("藍色調", "靛青", R.style.Theme_ChineseArtwork_Blue),
    PURPLE("紫色調", "藤紫", R.style.Theme_ChineseArtwork_Purple),
    PINK("粉色調", "桃粉", R.style.Theme_ChineseArtwork_Pink),
    MINERAL("石青石綠", "青綠山水", R.style.Theme_ChineseArtwork_Mineral),
    DARK("暗色調", "夜墨", R.style.Theme_ChineseArtwork_Dark);

    public final String label;
    public final String pigment;
    public final int style;

    Tone(String label, String pigment, int style) {
        this.label = label;
        this.pigment = pigment;
        this.style = style;
    }
}
