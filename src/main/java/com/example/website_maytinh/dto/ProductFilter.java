package com.example.website_maytinh.dto;

import com.example.website_maytinh.entity.ProductType;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Tham số lọc sản phẩm, bind trực tiếp từ query string:
 * /products?categoryId=3&minPrice=1000000&maxPrice=5000000&attr=1:Intel&attr=2:LGA1700&sort=price_asc&page=1
 * Cùng một thuộc tính chọn nhiều giá trị => OR; khác thuộc tính => AND.
 */
public class ProductFilter {

    private String q;
    private Integer categoryId;
    private ProductType type;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Boolean inStock;
    private String sort;
    private int page = 0;
    private int size = 12;
    /** Mỗi phần tử có dạng "attributeId:giá trị". */
    private List<String> attr = new ArrayList<>();

    /** attr -> {attributeId -> [giá trị...]} */
    public Map<Integer, List<String>> getAttrGroups() {
        Map<Integer, List<String>> groups = new LinkedHashMap<>();
        for (String s : attr) {
            int idx = s == null ? -1 : s.indexOf(':');
            if (idx <= 0 || idx == s.length() - 1) continue;
            try {
                Integer id = Integer.valueOf(s.substring(0, idx));
                groups.computeIfAbsent(id, k -> new ArrayList<>()).add(s.substring(idx + 1));
            } catch (NumberFormatException ignored) {
                // bỏ qua tham số rác
            }
        }
        return groups;
    }

    public boolean isFiltering() {
        return minPrice != null || maxPrice != null || Boolean.TRUE.equals(inStock) || !attr.isEmpty();
    }

    /** Query string giữ nguyên bộ lọc hiện tại và đổi sang trang pageNo (dùng cho link phân trang). */
    public String queryString(int pageNo) {
        StringJoiner sj = new StringJoiner("&");
        add(sj, "q", q);
        add(sj, "categoryId", categoryId);
        add(sj, "type", type);
        add(sj, "minPrice", minPrice == null ? null : minPrice.toPlainString());
        add(sj, "maxPrice", maxPrice == null ? null : maxPrice.toPlainString());
        if (Boolean.TRUE.equals(inStock)) add(sj, "inStock", "true");
        add(sj, "sort", sort);
        for (String a : attr) add(sj, "attr", a);
        if (pageNo > 0) add(sj, "page", pageNo);
        return sj.toString();
    }

    private static void add(StringJoiner sj, String name, Object value) {
        if (value == null || value.toString().isBlank()) return;
        sj.add(name + "=" + URLEncoder.encode(value.toString(), StandardCharsets.UTF_8));
    }

    public String getQ() { return q; }
    public void setQ(String q) { this.q = q; }
    public Integer getCategoryId() { return categoryId; }
    public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
    public ProductType getType() { return type; }
    public void setType(ProductType type) { this.type = type; }
    public BigDecimal getMinPrice() { return minPrice; }
    public void setMinPrice(BigDecimal minPrice) { this.minPrice = minPrice; }
    public BigDecimal getMaxPrice() { return maxPrice; }
    public void setMaxPrice(BigDecimal maxPrice) { this.maxPrice = maxPrice; }
    public Boolean getInStock() { return inStock; }
    public void setInStock(Boolean inStock) { this.inStock = inStock; }
    public String getSort() { return sort; }
    public void setSort(String sort) { this.sort = sort; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
    public List<String> getAttr() { return attr; }
    public void setAttr(List<String> attr) { this.attr = attr == null ? new ArrayList<>() : attr; }
}
