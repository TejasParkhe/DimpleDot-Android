package com.example.deempledot.DiscountBanner;

import java.util.Map;

public class DiscountBanner {
    private String id;
    private String image;
    private String title;
    private String subtitle;
    private Map<String, String> productList; // IDs of products to show

    public DiscountBanner() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getImage() { return image; }
    public String getTitle() { return title; }
    public String getSubtitle() { return subtitle; }
    public Map<String, String> getProductList() { return productList; }
}