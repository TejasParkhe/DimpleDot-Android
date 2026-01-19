package com.example.deempledot.CategoryFragment;

public class SidebarModel {
    private String id;
    private String name;
    private String icon;
    private Object originalData; // Can be Category or SubCategory

    public SidebarModel(String id, String name, String icon, Object originalData) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.originalData = originalData;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getIcon() { return icon; }
    public Object getOriginalData() { return originalData; }
}