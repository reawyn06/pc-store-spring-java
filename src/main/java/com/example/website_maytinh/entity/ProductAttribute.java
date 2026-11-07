package com.example.website_maytinh.entity;

import jakarta.persistence.*;

/** Bảng product_attributes: (product_id, attribute_id) -> value. Ví dụ: (CPU i5, Socket) -> 'LGA1700'. */
@Entity
@Table(name = "product_attributes")
public class ProductAttribute {

    @EmbeddedId
    private ProductAttributeId id = new ProductAttributeId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("productId")
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("attributeId")
    @JoinColumn(name = "attribute_id")
    private Attribute attribute;

    /** Cột trong DB tên "value" (đúng thiết kế); field đặt tên khác để tránh trùng từ khóa HQL. */
    @Column(name = "value", nullable = false, length = 255)
    private String attrValue;

    public ProductAttribute() {}

    public ProductAttribute(Product product, Attribute attribute, String attrValue) {
        this.product = product;
        this.attribute = attribute;
        this.attrValue = attrValue;
    }

    public ProductAttributeId getId() { return id; }
    public void setId(ProductAttributeId id) { this.id = id; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public Attribute getAttribute() { return attribute; }
    public void setAttribute(Attribute attribute) { this.attribute = attribute; }
    public String getAttrValue() { return attrValue; }
    public void setAttrValue(String attrValue) { this.attrValue = attrValue; }
}
