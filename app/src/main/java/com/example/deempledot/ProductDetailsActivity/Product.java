package com.example.deempledot.ProductDetailsActivity;

import java.util.Map;

public class Product {
    private String id;
    private String name;
    private String brandId;
    private double price;
    private double discount;
    private double rating;
    private int reviewCount;
    private String size;
    private String benefits;
    private String shortDescription;
    private String description;
    private String howToUse;
    private String ingredients;
    private int quantity = 1; // Added for cart functionality

    // Nested class for images
    private Images images;
    private Map<String, String> relatedProducts;
    private Map<String, String> tags;

    // Default constructor for Firebase
    public Product() {}

    // Inner class for Images
    public static class Images {
        private String main;
        private Map<String, String> gallery;

        public Images() {}

        public String getMain() { return main; }
        public void setMain(String main) { this.main = main; }

        public Map<String, String> getGallery() { return gallery; }
        public void setGallery(Map<String, String> gallery) { this.gallery = gallery; }
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBrandId() { return brandId; }
    public void setBrandId(String brandId) { this.brandId = brandId; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public double getDiscount() { return discount; }
    public void setDiscount(double discount) { this.discount = discount; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public String getBenefits() { return benefits; }
    public void setBenefits(String benefits) { this.benefits = benefits; }

    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getHowToUse() { return howToUse; }
    public void setHowToUse(String howToUse) { this.howToUse = howToUse; }

    public String getIngredients() { return ingredients; }
    public void setIngredients(String ingredients) { this.ingredients = ingredients; }

    public Images getImages() { return images; }
    public void setImages(Images images) { this.images = images; }

    public Map<String, String> getRelatedProducts() { return relatedProducts; }
    public void setRelatedProducts(Map<String, String> relatedProducts) { this.relatedProducts = relatedProducts; }

    public Map<String, String> getTags() { return tags; }
    public void setTags(Map<String, String> tags) { this.tags = tags; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    // Helper methods
    public double getDiscountedPrice() {
        return price - (price * discount / 100);
    }

    public double getTotalPrice() {
        return getDiscountedPrice() * quantity;
    }

    public String getMainImage() {
        if (images != null && images.getMain() != null) {
            return images.getMain();
        }
        return null;
    }

    public String getFormattedPrice() {
        return String.format("₹%.2f", getDiscountedPrice());
    }

    public String getFormattedOriginalPrice() {
        return String.format("₹%.2f", price);
    }

    public String getFormattedTotalPrice() {
        return String.format("₹%.2f", getTotalPrice());
    }

    public void incrementQuantity() {
        this.quantity++;
    }

    public void decrementQuantity() {
        if (this.quantity > 1) {
            this.quantity--;
        }
    }
}