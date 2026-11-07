package com.example.website_maytinh.entity;

import java.math.BigDecimal;
import java.util.*;

/** One session cart, with independent lines for store purchases and grouped builds. */
public class Cart {
    private final List<CartItem> items = new ArrayList<>();
    public List<CartItem> getItems() { return Collections.unmodifiableList(items); }
    public int getTotalQuantity() { return items.stream().mapToInt(CartItem::getQuantity).sum(); }
    public BigDecimal getTotalAmount() { return items.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add); }
    public int quantityOf(Long id) {
        return items.stream().filter(i -> id.equals(i.getProduct().getId())).mapToInt(CartItem::getQuantity).sum();
    }
    public CartItem retail(Long id) {
        return items.stream().filter(i -> i.getGroupId()==null && id.equals(i.getProduct().getId())).findFirst().orElse(null);
    }
    public void addItem(Product p, int quantity) {
        CartItem line = retail(p.getId());
        if (line == null) items.add(new CartItem(p,quantity));
        else { line.setProduct(p); line.setQuantity(line.getQuantity()+quantity); }
    }
    public void addBuild(List<CartItem> lines) { items.addAll(lines); }
    public void removeBuild(String id) { items.removeIf(i -> id.equals(i.getGroupId())); }
    public void removeItem(Long id) { items.remove(retail(id)); }
    public void clear() { items.clear(); }
}
