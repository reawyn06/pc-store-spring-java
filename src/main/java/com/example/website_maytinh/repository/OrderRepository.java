package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.Order;
import com.example.website_maytinh.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from OrderApprovalLock g where g.id = 1")
    java.util.Optional<com.example.website_maytinh.entity.OrderApprovalLock> checkoutGate();

    default void lockCheckoutGate() {
        checkoutGate().orElseThrow(() -> new IllegalStateException("Chưa có khóa xử lý đơn hàng. Hãy cập nhật database."));
    }

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.status = :status order by o.id")
    List<Order> lockByStatus(@Param("status") OrderStatus status);

    List<Order> findByUserId(Long userId);

    List<Order> findByStatus(OrderStatus status);

    // ===== Phục vụ Admin: danh sách đơn hàng =====
    List<Order> findAllByOrderByOrderDateDesc();

    List<Order> findByStatusOrderByOrderDateDesc(OrderStatus status);

    // ===== Phục vụ Thống kê (Module 5) =====

    // Doanh thu + số đơn theo từng tháng trong khoảng thời gian (chỉ tính các trạng thái đã bán)
    // Kết quả: [year, month, tổng tiền, số đơn]
    @Query("SELECT YEAR(o.orderDate), MONTH(o.orderDate), SUM(o.totalAmount), COUNT(o) " +
            "FROM Order o " +
            "WHERE o.status IN :statuses AND o.orderDate >= :from AND o.orderDate < :to " +
            "GROUP BY YEAR(o.orderDate), MONTH(o.orderDate)")
    List<Object[]> sumRevenueByMonth(@Param("statuses") Collection<OrderStatus> statuses,
                                     @Param("from") LocalDateTime from,
                                     @Param("to") LocalDateTime to);

    // Số đơn theo từng trạng thái trong khoảng thời gian
    // Kết quả: [trạng thái, số đơn]
    @Query("SELECT o.status, COUNT(o) FROM Order o " +
            "WHERE o.orderDate >= :from AND o.orderDate < :to " +
            "GROUP BY o.status")
    List<Object[]> countByStatusBetween(@Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id=:id")
    java.util.Optional<Order> lockOrder(@Param("id") Long id);

    interface LockedStatus {
        String getStatus();
        String getReason();
    }

    // A scalar locking read bypasses the persistence context and the repeatable-read snapshot.
    @Query(value = "SELECT status, cancellation_reason AS reason FROM orders WHERE id = :id FOR UPDATE", nativeQuery = true)
    LockedStatus currentLockedStatus(@Param("id") Long id);
}
