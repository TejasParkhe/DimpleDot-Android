package com.example.deempledot.HomeFragment;

import com.example.deempledot.CategoryFragment.CategoryItem;
import com.example.deempledot.ProductDetailsActivity.Product;
import java.util.List;

public class HomeSectionModel {
    private String title;
    private List<CategoryItem> items;
    private List<Product> products;
    private boolean isProductSection;
    private String sectionType; // "GRID" or "HORIZONTAL"

    // Constructor for category items grid
    public HomeSectionModel(String title, List<CategoryItem> items) {
        this.title = title;
        this.items = items;
        this.products = null;
        this.isProductSection = false;
        this.sectionType = "GRID";
    }

    // Constructor for horizontal product sections
    public HomeSectionModel(String title, List<Product> products, boolean isProductSection) {
        this.title = title;
        this.products = products;
        this.items = null;
        this.isProductSection = true;
        this.sectionType = "HORIZONTAL";
    }

    public String getTitle() { return title; }
    public List<CategoryItem> getItems() { return items; }
    public List<Product> getProducts() { return products; }
    public boolean isProductSection() { return isProductSection; }
    public String getSectionType() { return sectionType; }
}