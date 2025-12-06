package com.example.deempledot.CategoryFragment;



import java.util.Map;

public class SubCategory {
    private String id;
    private String name;
    private String icon;
    private Map<String, CategoryItem> items;

    public SubCategory() {
        // Required for Firebase
    }

    public SubCategory(String id, String name, String icon, Map<String, CategoryItem> items) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.items = items;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public Map<String, CategoryItem> getItems() { return items; }
    public void setItems(Map<String, CategoryItem> items) { this.items = items; }
}
