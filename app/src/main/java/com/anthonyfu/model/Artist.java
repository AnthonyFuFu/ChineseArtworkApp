package com.anthonyfu.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** 藝術家。 */
public class Artist {

    public enum Period {
        @SerializedName("ancient") ANCIENT("古代"),
        @SerializedName("modern") MODERN("近現代"),
        @SerializedName("contemporary") CONTEMPORARY("當代");

        public final String label;

        Period(String label) {
            this.label = label;
        }
    }

    public int id;
    public String name;
    public Period period;
    /** 朝代與生卒年。 */
    public String era;
    public String field;
    public String bio;
    public List<String> works;
    public String imageUrl;
}
