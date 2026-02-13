package com.example.deempledot.CategoryFragment;

import java.util.Map;

public class Category {
    private String id;
    private String name;
    private String icon;
    private String color;
    private Map<String, SubCategory> subcategories;
    private Map<String, CategoryItem> items; // For categories with direct items

    public Category() {
        // Required for Firebase
    }

    private int rank; // Add this field
    public int getRank() { return rank; }
    public void setRank(int rank) { this.rank = rank; }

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
    public void setSubcategories(Map<String, SubCategory> subcategories) {
        this.subcategories = subcategories;
    }

    // Getter and setter for direct items
    public Map<String, CategoryItem> getItems() { return items; }
    public void setItems(Map<String, CategoryItem> items) {
        this.items = items;
    }
}