package com.example.deempledot.HomeFragment;

import com.example.deempledot.CategoryFragment.CategoryItem;
import java.util.List;

public class HomeSectionModel {
    private String title;
    private List<CategoryItem> items;

    public HomeSectionModel(String title, List<CategoryItem> items) {
        this.title = title;
        this.items = items;
    }

    public String getTitle() { return title; }
    public List<CategoryItem> getItems() { return items; }
}