package com.example.website_maytinh.service;

import com.example.website_maytinh.entity.Order;
import com.example.website_maytinh.entity.OrderStatus;
import com.example.website_maytinh.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Duyệt đơn hàng (Admin).
 * Luồng trạng thái: PENDING -> CONFIRMED -> SHIPPING -> COMPLETED
 * Có thể hủy (CANCELLED) từ PENDING / CONFIRMED / SHIPPING.
 *
 * Tồn kho:
 *  - Chuyển sang CONFIRMED: trừ kho.
 *  - Hủy đơn đã CONFIRMED / SHIPPING: hoàn kho.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class DonHangService {

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
            OrderStatus.PENDING, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED),
            OrderStatus.SHIPPING, EnumSet.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED),
            OrderStatus.COMPLETED, EnumSet.noneOf(OrderStatus.class),
            OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class)
    );

    private final jakarta.persistence.EntityManager entityManager;
    private final OrderRepository orderRepository;
    private final KhoService stockService;

    public void updateStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.lockOrder(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Đơn hàng không tồn tại."));

        // A managed Order may have been loaded before another transaction committed.
        entityManager.refresh(order, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        OrderStatus current = order.getStatus();
        if (current == newStatus) return;

        if (!TRANSITIONS.get(current).contains(newStatus)) {
            throw new IllegalStateException("Không thể chuyển đơn từ \"" + statusLabel(current)
                    + "\" sang \"" + statusLabel(newStatus) + "\".");
        }

        if (newStatus == OrderStatus.CONFIRMED) {
            stockService.deductForOrder(order);
        } else if (newStatus == OrderStatus.CANCELLED
                && (current == OrderStatus.CONFIRMED || current == OrderStatus.SHIPPING)) {
            stockService.restoreForOrder(order);
        }

        order.setStatus(newStatus);
    }

    public List<OrderStatus> allowedNextStatuses(Order order) {
        return new ArrayList<>(TRANSITIONS.get(order.getStatus()));
    }

    public static String statusLabel(OrderStatus status) {
        return switch (status) {
            case PENDING -> "Chờ xử lý";
            case CONFIRMED -> "Đã xác nhận";
            case SHIPPING -> "Đang giao";
            case COMPLETED -> "Đã hoàn thành";
            case CANCELLED -> "Đã hủy";
        };
    }
}
