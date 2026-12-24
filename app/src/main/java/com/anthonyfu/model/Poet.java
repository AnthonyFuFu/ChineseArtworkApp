package com.anthonyfu.model;

import java.util.List;

/** 詩詞的作者。 */
public class Poet {
    public int id;
    public String name;
    public String courtesyName;
    public String pseudonymName;
    public String description;
    public List<Poem> poems;

    /** 作者的字與號，例如「字太白，號青蓮居士」。 */
    public String aliases() {
        String courtesy = courtesyName == null ? "" : "字" + courtesyName;
        String pseudonym = pseudonymName == null ? "" : "號" + pseudonymName;
        return courtesy + (courtesy.isEmpty() || pseudonym.isEmpty() ? "" : "，") + pseudonym;
    }
}
