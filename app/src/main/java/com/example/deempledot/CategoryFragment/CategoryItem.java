package com.example.deempledot.CategoryFragment;

import java.util.HashMap;
import java.util.Map;

public class CategoryItem {
    private String id;
    private String name;
    private String icon;
    // Map to hold Product IDs (Key = ID, Value = true)
    private Map<String, Boolean> ProductList = new HashMap<>();

    public CategoryItem() {
        // Required for Firebase
    }
    private int rank; // Add this field
    public int getRank() { return rank; }
    public void setRank(int rank) { this.rank = rank; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    // Getter and Setter for ProductList
    public Map<String, Boolean> getProductList() { return ProductList; }
    public void setProductList(Map<String, Boolean> productList) { ProductList = productList; }
}