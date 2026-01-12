package com.example.deempledot.CategoryFragment;

public class SearchResult {
    public static final int TYPE_CATEGORY = 1;
    public static final int TYPE_SUBCATEGORY = 2;
    public static final int TYPE_ITEM = 3;
    public static final int TYPE_PRODUCT = 4; // Added for Products

    private String id;
    private String name;
    private String icon;
    private int type;
    private Object sourceObject;

    public SearchResult(String id, String name, String icon, int type, Object sourceObject) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.type = type;
        this.sourceObject = sourceObject;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getIcon() { return icon; }
    public int getType() { return type; }
    public Object getSourceObject() { return sourceObject; }
}