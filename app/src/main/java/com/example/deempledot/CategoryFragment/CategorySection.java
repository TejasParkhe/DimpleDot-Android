package com.example.deempledot.CategoryFragment;

import java.util.List;

public class CategorySection {
    private String categoryName;
    private List<DisplayItem> items;

    public CategorySection(String categoryName, List<DisplayItem> items) {
        this.categoryName = categoryName;
        this.items = items;
    }

    public String getCategoryName() { return categoryName; }
    public List<DisplayItem> getItems() { return items; }
}