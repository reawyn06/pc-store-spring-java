package com.example.website_maytinh.dto;

import com.example.website_maytinh.entity.ProductType;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.NumberFormat;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Dữ liệu form thêm/sửa sản phẩm ở trang Admin. */
public class ProductForm {

    private Long id;

    @NotBlank(message = "Nhập mã SKU")
    @Size(max = 50, message = "SKU tối đa 50 ký tự")
    private String sku;

    @NotBlank(message = "Nhập tên sản phẩm")
    @Size(max = 255, message = "Tên tối đa 255 ký tự")
    private String name;

    @NotNull(message = "Nhập giá bán")
    @DecimalMin(value = "0", message = "Giá không được âm")
    @Digits(integer = 13, fraction = 0, message = "Giá phải là số nguyên (VNĐ)")
    private BigDecimal price;

    @NotNull(message = "Nhập số lượng tồn")
    @Min(value = 0, message = "Tồn kho không được âm")
    private Integer stockQuantity = 0;

    @NotNull(message = "Chọn loại sản phẩm")
    private ProductType productType = ProductType.COMPONENT;

    @NotNull(message = "Chọn danh mục")
    private Integer categoryId;


    /** Chỉ dùng để hiển thị ảnh hiện tại khi sửa. */
    private String thumbnail;

    /** attributeId -> giá trị. Input có name="attrValues[ID]". Để trống = không có thông số này. */
    private Map<Integer, String> attrValues = new LinkedHashMap<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }
    public ProductType getProductType() { return productType; }
    public void setProductType(ProductType productType) { this.productType = productType; }
    public Integer getCategoryId() { return categoryId; }
    public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
    public String getThumbnail() { return thumbnail; }
    public void setThumbnail(String thumbnail) { this.thumbnail = thumbnail; }
    public Map<Integer, String> getAttrValues() { return attrValues; }
    public void setAttrValues(Map<Integer, String> attrValues) { this.attrValues = attrValues; }
}
