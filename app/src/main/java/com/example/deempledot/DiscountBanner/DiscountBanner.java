package com.example.deempledot.DiscountBanner;

import java.util.Map;

public class DiscountBanner {
    private String image;
    private String title;
    private String subtitle;
    private Map<String, String> productList; // Key: "p1", Value: "productID"

    public DiscountBanner() {
        // Empty constructor for Firebase
    }

    public DiscountBanner(String image, String title, String subtitle, Map<String, String> productList) {
        this.image = image;
        this.title = title;
        this.subtitle = subtitle;
        this.productList = productList;
    }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }

    public Map<String, String> getProductList() { return productList; }
    public void setProductList(Map<String, String> productList) { this.productList = productList; }
}