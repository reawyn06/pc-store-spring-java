package com.example.website_maytinh.entity;

import java.math.BigDecimal;

public class CartItem {
    private Product product;
    private int quantity;
    private String groupId;
    private String groupName;
    public String getGroupId() { return groupId; }
    public String getGroupName() { return groupName; }
    public CartItem(Product p,int quantity,String groupId,String groupName) {
        this(p,quantity);
        this.groupId=groupId;
        this.groupName=groupName;
    }

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    // Tính thành tiền của từng dòng sản phẩm (price * quantity)
    public BigDecimal getSubtotal() {
        if (product != null && product.getPrice() != null) {
            return product.getPrice().multiply(BigDecimal.valueOf(quantity));
        }
        return BigDecimal.ZERO;
    }
}