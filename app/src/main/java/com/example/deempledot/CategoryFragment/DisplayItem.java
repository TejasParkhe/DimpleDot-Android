package com.example.deempledot.CategoryFragment;

public class DisplayItem {
    private String id;
    private String name;
    private String icon;
    private String parentCategoryId;
    private boolean isSubCategory; // True if SubCategory, False if Direct Item

    public DisplayItem(String id, String name, String icon, String parentCategoryId, boolean isSubCategory) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.parentCategoryId = parentCategoryId;
        this.isSubCategory = isSubCategory;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getIcon() { return icon; }
    public String getParentCategoryId() { return parentCategoryId; }
    public boolean isSubCategory() { return isSubCategory; }
}