package com.example.deempledot.CategoryFragment;



public class CategoryItem {
    private String id;
    private String name;
    private String icon;

    public CategoryItem() {
        // Required for Firebase
    }

    public CategoryItem(String id, String name, String icon) {
        this.id = id;
        this.name = name;
        this.icon = icon;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
}
