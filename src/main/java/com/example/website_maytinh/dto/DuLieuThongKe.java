package com.example.website_maytinh.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Dữ liệu cho trang Dashboard (Admin). */
@Getter
@AllArgsConstructor
public class DuLieuThongKe {
    private final int year;
    private final BigDecimal totalRevenue;
    private final BigDecimal totalProfit;
    private final long soldOrders;

    /** Số đơn theo trạng thái, key = tên enum (PENDING, CONFIRMED...). */
    private final Map<String, Long> statusCounts;

    // Dữ liệu biểu đồ doanh thu theo tháng
    private final List<String> monthLabels;
    private final List<Double> monthRevenue;

    // Top sản phẩm bán chạy (theo số lượng)
    private final List<DoanhSoSanPham> topProducts;
    private final List<String> topLabels;
    private final List<Long> topQuantities;
}
