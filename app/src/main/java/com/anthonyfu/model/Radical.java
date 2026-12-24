package com.anthonyfu.model;

import java.util.List;

/** 康熙部首與字典收錄的所屬字；後端已按康熙部首順序排列。 */
public class Radical {

    /** 同一「部首外筆畫數」的字。 */
    public static class Group {
        public int strokes;
        public List<String> characters;

        public String label() {
            return strokes == 0 ? "部首本字" : "加 " + strokes + " 畫";
        }
    }

    private static final String[] DIGITS = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};

    public String radical;
    /** 作偏旁時的變形，例如 水 → 氵；沒有則為空字串。 */
    public String variants;
    public int strokes;
    public List<Group> groups;

    public int count() {
        int count = 0;
        for (Group group : groups) count += group.characters.size();
        return count;
    }

    /** 是否為這個部首本身、它的變形，或所屬的字。 */
    public boolean contains(String character) {
        if (radical.equals(character) || variants.contains(character)) return true;
        for (Group group : groups) {
            if (group.characters.contains(character)) return true;
        }
        return false;
    }

    /** 反查一個字的部首，查不到時為 null。 */
    public static Radical containing(List<Radical> radicals, String character) {
        for (Radical radical : radicals) {
            if (radical.contains(character)) return radical;
        }
        return null;
    }

    /** 筆畫數的中文標題，例如「十二畫」。 */
    public static String strokeLabel(int strokes) {
        return (strokes >= 10 ? "十" : "") + DIGITS[strokes % 10] + "畫";
    }
}
