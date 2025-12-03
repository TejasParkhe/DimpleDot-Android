package com.example.deempledot.Banner;

public class Banner {
    private String id;
    private String imageUrl;
    private String productId;
    private String title;

    // Empty constructor required for Firebase
    public Banner() {
    }

    public Banner(String id, String imageUrl, String productId, String title) {
        this.id = id;
        this.imageUrl = imageUrl;
        this.productId = productId;
        this.title = title;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
}