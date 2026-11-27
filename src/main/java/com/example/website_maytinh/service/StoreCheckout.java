package com.example.website_maytinh.service;

import com.example.website_maytinh.dto.BuildPcDto.*;
import com.example.website_maytinh.entity.*;
import com.example.website_maytinh.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.*;

@Service
@RequiredArgsConstructor
public class StoreCheckout {
    private final BuildPcService builder;
    private final ProductRepository products;
    private final OrderRepository orders;
    private final UserRepository users;

    @Transactional(readOnly=true)
    public void addBuild(Cart cart, Request request, int number) {
        Quote quote = builder.quote(request);
        verify(quote);
        String group = UUID.randomUUID().toString();
        List<CartItem> pending = new ArrayList<>();
        for (Line line : quote.lines()) {
            Product p = products.findById(line.product().id()).orElseThrow();
            checkStock(p, cart.quantityOf(p.getId()) + line.quantity());
            pending.add(new CartItem(p, line.quantity(), group, "Cấu hình " + number));
        }
        cart.addBuild(pending);
    }

    private static void verify(Quote quote) {
        if (quote.lines().isEmpty()) throw new IllegalArgumentException("Hãy chọn linh kiện cho cấu hình.");
        if (quote.hasErrors()) throw new IllegalArgumentException(quote.checks().stream()
                .filter(c -> c.level().equals("error")).findFirst().orElseThrow().message());
    }
    public static void checkStock(Product p, int quantity) {
        if (quantity < 1 || p.getStockQuantity()==null || quantity > p.getStockQuantity())
            throw new IllegalArgumentException("Số lượng vượt tồn kho của " + p.getName());
    }
    @Transactional
    public Order place(Cart cart, String username, Order order) {
        if (cart.getItems().isEmpty()) throw new IllegalArgumentException("Giỏ hàng đang trống.");
        orders.lockCheckoutGate();
        Map<Long,Integer> totals = new TreeMap<>();
        Map<String,List<Item>> builds = new LinkedHashMap<>();
        for (CartItem item : cart.getItems()) {
            Long id=item.getProduct().getId();
            totals.merge(id,item.getQuantity(),Integer::sum);
            if (item.getGroupId()!=null) builds.computeIfAbsent(item.getGroupId(),k->new ArrayList<>()).add(new Item(id,item.getQuantity()));
        }
        Map<Long,Product> current = new HashMap<>();
        for (Product p : products.lockProducts(totals.keySet())) {
            checkStock(p,totals.get(p.getId()));
            current.put(p.getId(),p);
        }
        if (totals.size()!=current.size()) throw new IllegalArgumentException("Một sản phẩm đã ngừng bán. Hãy cập nhật giỏ hàng.");
        for (List<Item> build : builds.values()) verify(builder.quote(new Request(build)));
        List<OrderDetail> details = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            Product p = current.get(item.getProduct().getId());
            if (p.getPrice().compareTo(item.getProduct().getPrice())!=0) {
                item.setProduct(p);
                throw new IllegalArgumentException("Giá đã thay đổi. Vui lòng kiểm tra lại giỏ hàng trước khi đặt.");
            }
            OrderDetail d = new OrderDetail();
            d.setOrder(order); d.setProduct(p); d.setUnitPrice(p.getPrice()); d.setQuantity(item.getQuantity());
            details.add(d);
        }
        order.setOrderDetails(details);
        User customer = users.findByUsername(username).orElseThrow();
        order.setUser(customer);
        if (order.getReceiverEmail() == null || order.getReceiverEmail().isBlank()) {
            order.setReceiverEmail(customer.getEmail());
        }
        order.setTotalAmount(cart.getTotalAmount());
        order.setStatus(OrderStatus.PENDING);
        return orders.save(order);
    }
    @Transactional
    public void cancel(Long id,String username) {
        Order order=orders.lockOrder(id).orElseThrow(()->new IllegalArgumentException("Không tìm thấy đơn."));
        if (order.getUser()==null || !username.equals(order.getUser().getUsername())
                || !OrderStatus.PENDING.name().equals(orders.currentLockedStatus(id).getStatus()))
            throw new IllegalArgumentException("Chỉ được hủy đơn của bạn khi đang chờ xử lý.");
        order.setCancellationReason("Khách hàng yêu cầu hủy đơn.");
        order.setStatus(OrderStatus.CANCELLED);
    }
}
