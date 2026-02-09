package com.example.deempledot.Banner;

import java.util.Map;

public class Banner {
    private String id;
    private String imageUrl;
    private String productId;
    private String title;
    private Map<String, String> ProductList; // Add this field
    private Integer rank; // New field for ranking

    // Empty constructor required for Firebase
    public Banner() {
    }

    public Banner(String id, String imageUrl, String productId, String title, Map<String, String> productList, Integer rank) {
        this.id = id;
        this.imageUrl = imageUrl;
        this.productId = productId;
        this.title = title;
        this.ProductList = productList;
        this.rank = rank;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    // Add getter and setter for ProductList
    public Map<String, String> getProductList() { return ProductList; }
    public void setProductList(Map<String, String> productList) { this.ProductList = productList; }

    // New: Getter and setter for rank
    public Integer getRank() { return rank; }
    public void setRank(Integer rank) { this.rank = rank; }

    // Helper method to check if this banner has multiple products
    public boolean hasMultipleProducts() {
        return ProductList != null && !ProductList.isEmpty();
    }

    // Helper method to check if this banner has a single product
    public boolean hasSingleProduct() {
        return productId != null && !productId.equals("null") && !productId.isEmpty();
    }
}