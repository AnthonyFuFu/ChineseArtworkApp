package com.anthonyfu.model;

import java.util.List;

/** 朝代與它的詩詞作者。 */
public class Dynasty {
    public int id;
    public String name;
    public String description;
    public List<Poet> authors;
}
