package com.example.website_maytinh.service;

/** Only the ten core groups take part in hardware compatibility checks. */
public final class BuildPcCatalogPolicy {
    private BuildPcCatalogPolicy() {}
    public static final int MAX_GROUPS = 19;
    public static boolean selectable(Integer category) {
        return category != null && category >= 7 && category <= 25;
    }
    public static boolean core(Integer category) {
        return category != null && category >= 7 && category <= 16;
    }
    public static boolean multiple(Integer category) {
        return selectable(category) && (category == 10 || category == 11 || category == 12 || category >= 17);
    }
}
