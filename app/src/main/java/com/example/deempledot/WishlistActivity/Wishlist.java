package com.example.deempledot.WishlistActivity;

public class Wishlist {
    private String id;
    private String productId;
    private String name;
    private String imageUrl;
    private double price; // Original Price
    private double discount;
    private long timestamp;

    public Wishlist() {
        // Default constructor for Firebase
    }

    public Wishlist(String productId, String name, String imageUrl,
                    double price, double discount) {
        this.productId = productId;
        this.name = name;
        this.imageUrl = imageUrl;
        this.price = price;
        this.discount = discount;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public double getDiscount() { return discount; }
    public void setDiscount(double discount) { this.discount = discount; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    // Helper method to get discounted price
    public double getDiscountedPrice() {
        return price - (price * discount / 100);
    }
}