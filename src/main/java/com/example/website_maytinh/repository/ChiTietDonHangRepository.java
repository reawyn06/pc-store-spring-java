package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.OrderDetail;
import com.example.website_maytinh.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface ChiTietDonHangRepository extends JpaRepository<OrderDetail, Long> {

    // Doanh số theo từng sản phẩm (chỉ các đơn đã bán).
    // Kết quả: [product_id, tên, loại (ProductType), tổng số lượng, tổng doanh thu]
    @Query("SELECT d.product.id, d.product.name, d.product.productType, SUM(d.quantity), SUM(d.quantity * d.unitPrice) " +
            "FROM OrderDetail d JOIN d.order o " +
            "WHERE o.status IN :statuses AND o.orderDate >= :from AND o.orderDate < :to " +
            "GROUP BY d.product.id, d.product.name, d.product.productType")
    List<Object[]> sumSalesByProduct(@Param("statuses") Collection<OrderStatus> statuses,
                                     @Param("from") LocalDateTime from,
                                     @Param("to") LocalDateTime to);
}
