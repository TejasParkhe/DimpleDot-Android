package com.example.deempledot.CategoryFragment;



import java.util.List;
import java.util.Map;

public class Category {
    private String id;
    private String name;
    private String icon;
    private String color;
    private Map<String, SubCategory> subcategories;

    public Category() {
        // Required for Firebase
    }

    public Category(String id, String name, String icon, String color, Map<String, SubCategory> subcategories) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.color = color;
        this.subcategories = subcategories;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public Map<String, SubCategory> getSubcategories() { return subcategories; }
    public void setSubcategories(Map<String, SubCategory> subcategories) { this.subcategories = subcategories; }
}
