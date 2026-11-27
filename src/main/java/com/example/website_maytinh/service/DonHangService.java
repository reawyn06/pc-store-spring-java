package com.example.website_maytinh.service;

import com.example.website_maytinh.entity.Order;
import com.example.website_maytinh.entity.OrderStatus;
import com.example.website_maytinh.repository.OrderRepository;
import com.example.website_maytinh.repository.ShippingCarrierRepository;
import com.example.website_maytinh.entity.ShippingCarrier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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

    private final OrderRepository orderRepository;
    private final KhoService stockService;
    private final EmailService emailService;
    private final ShippingCarrierRepository carriers;

    @Transactional(readOnly = true)
    public List<ShippingCarrier> availableCarriers() {
        return carriers.findAllByOrderByNameAsc();
    }

    public record Update(OrderStatus status, String reason, int cancelledOrders) {}

    public Update updateStatus(Long orderId, OrderStatus newStatus) {
        return updateStatus(orderId, newStatus, null);
    }

    public Update updateStatus(Long orderId, OrderStatus newStatus, Long carrierId) {
        orderRepository.lockCheckoutGate();
        Order order = orderRepository.lockOrder(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Đơn hàng không tồn tại."));

        var locked = orderRepository.currentLockedStatus(orderId);
        OrderStatus current = OrderStatus.valueOf(locked.getStatus());
        if (current == newStatus || (current == OrderStatus.CANCELLED && newStatus == OrderStatus.CONFIRMED)) {
            return new Update(current, locked.getReason(), 0);
        }

        if (!TRANSITIONS.get(current).contains(newStatus)) {
            throw new IllegalStateException("Không thể chuyển đơn từ \"" + statusLabel(current)
                    + "\" sang \"" + statusLabel(newStatus) + "\".");
        }

        if (newStatus == OrderStatus.CONFIRMED) return confirm(order);
        if (newStatus == OrderStatus.SHIPPING) {
            if (carrierId == null) throw new IllegalArgumentException("Hãy chọn đơn vị vận chuyển.");
            ShippingCarrier carrier = carriers.findById(carrierId)
                    .orElseThrow(() -> new IllegalArgumentException("Đơn vị vận chuyển không tồn tại."));
            order.setCarrier(carrier);
            order.setShippingCarrier(carrier.getName());
            order.setTrackingNumber(carrier.issueTrackingNumber(order.getId()));
            order.setShippedAt(LocalDateTime.now());
        } else if (newStatus == OrderStatus.COMPLETED) {
            order.setDeliveredAt(LocalDateTime.now());
        } else if (newStatus == OrderStatus.CANCELLED) {
            if (current == OrderStatus.CONFIRMED || current == OrderStatus.SHIPPING) {
                stockService.restoreForOrder(order);
            }
            cancel(order, current == OrderStatus.SHIPPING
                    ? "Giao hàng không thành công, hàng đã được trả về kho."
                    : "Cửa hàng đã hủy đơn.");
        }

        order.setStatus(newStatus);
        return new Update(newStatus, order.getCancellationReason(), 0);
    }

    private Update confirm(Order order) {
        List<Order> pending = orderRepository.lockByStatus(OrderStatus.PENDING);
        var requirements = stockService.requirementsOf(order.getOrderDetails());
        var deduction = stockService.deductForOrder(requirements);
        if (deduction.shortage() != null) {
            cancel(order, deduction.shortage());
            return new Update(OrderStatus.CANCELLED, order.getCancellationReason(), 0);
        }

        order.setStatus(OrderStatus.CONFIRMED);
        int cancelled = 0;
        for (Order other : pending) {
            if (other.getId().equals(order.getId())) continue;
            String reason = stockService.competingShortage(other, requirements, deduction.products());
            if (reason != null) {
                cancel(other, "Một đơn khác được duyệt trước. " + reason);
                cancelled++;
            }
        }
        return new Update(OrderStatus.CONFIRMED, null, cancelled);
    }

    private void cancel(Order order, String reason) {
        String storedReason = reason.substring(0, Math.min(reason.length(), 255));
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(storedReason);
        String recipient = order.getReceiverEmail();
        if ((recipient == null || recipient.isBlank()) && order.getUser() != null) {
            recipient = order.getUser().getEmail();
        }
        emailService.notifyCancellationAfterCommit(recipient, order.getId(), storedReason);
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
