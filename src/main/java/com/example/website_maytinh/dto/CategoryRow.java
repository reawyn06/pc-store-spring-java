package com.example.website_maytinh.dto;

import com.example.website_maytinh.entity.Category;

/** Một dòng trong cây danh mục đã được làm phẳng (kèm độ sâu để thụt lề). */
public class CategoryRow {
    private final Category category;
    private final int depth;

    public CategoryRow(Category category, int depth) {
        this.category = category;
        this.depth = depth;
    }

    public Category getCategory() { return category; }
    public int getDepth() { return depth; }
    public String getLabel() { return "— ".repeat(depth) + category.getName(); }
}
