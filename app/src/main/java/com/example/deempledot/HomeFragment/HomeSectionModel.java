package com.example.deempledot.HomeFragment;

import com.example.deempledot.CategoryFragment.CategoryItem;
import com.example.deempledot.ProductDetailsActivity.Product;
import java.util.List;

public class HomeSectionModel {
    private String title;
    private List<CategoryItem> items;
    private List<Product> products;
    private boolean isProductSection;

    // Constructor for category items
    public HomeSectionModel(String title, List<CategoryItem> items) {
        this.title = title;
        this.items = items;
        this.products = null;
        this.isProductSection = false;
    }

    // Constructor for products - use a different parameter signature
    public HomeSectionModel(String title, List<Product> products, boolean forProducts) {
        this.title = title;
        this.products = products;
        this.items = null;
        this.isProductSection = true;
    }

    public String getTitle() { return title; }
    public List<CategoryItem> getItems() { return items; }
    public List<Product> getProducts() { return products; }
    public boolean isProductSection() { return isProductSection; }
}