package com.example.website_maytinh.entity;

public enum ProductType {
    COMPONENT("Linh kiện"),
    PREBUILT_PC("PC ráp sẵn");

    private final String label;

    ProductType(String label) { this.label = label; }

    public String getLabel() { return label; }
}
