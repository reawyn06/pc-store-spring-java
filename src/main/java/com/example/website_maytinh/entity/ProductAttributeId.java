package com.example.website_maytinh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class ProductAttributeId implements Serializable {

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "attribute_id")
    private Integer attributeId;

    public ProductAttributeId() {}

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Integer getAttributeId() { return attributeId; }
    public void setAttributeId(Integer attributeId) { this.attributeId = attributeId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProductAttributeId that)) return false;
        return Objects.equals(productId, that.productId) && Objects.equals(attributeId, that.attributeId);
    }

    @Override
    public int hashCode() { return Objects.hash(productId, attributeId); }
}
