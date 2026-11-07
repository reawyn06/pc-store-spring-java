package com.example.website_maytinh.service;

import com.example.website_maytinh.dto.DuLieuThongKe;
import com.example.website_maytinh.dto.DoanhSoSanPham;
import com.example.website_maytinh.entity.OrderStatus;
import com.example.website_maytinh.entity.PrebuiltComponent;
import com.example.website_maytinh.entity.ProductType;
import com.example.website_maytinh.repository.ChiTietNhapHangRepository;
import com.example.website_maytinh.repository.ChiTietDonHangRepository;
import com.example.website_maytinh.repository.OrderRepository;
import com.example.website_maytinh.repository.PrebuiltComponentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Thống kê Dashboard (Module 5).
 * - Doanh thu: tổng tiền các đơn đã xác nhận / đang giao / hoàn thành trong năm.
 * - Lợi nhuận = doanh thu - giá vốn. Giá vốn = giá nhập trung bình (bảng import_order_details) x số lượng bán.
 *   Với PC ráp sẵn, giá vốn = tổng giá vốn các linh kiện cấu thành.
 * - Top bán chạy: sắp xếp theo số lượng bán.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ThongKeService {

    /** Các trạng thái được tính là đã bán (đã trừ kho). */
    private static final List<OrderStatus> SOLD_STATUSES =
            List.of(OrderStatus.CONFIRMED, OrderStatus.SHIPPING, OrderStatus.COMPLETED);

    private static final int TOP_LIMIT = 10;
    private static final int CHART_TOP = 5;

    private final OrderRepository orderRepository;
    private final ChiTietDonHangRepository orderDetailRepository;
    private final ChiTietNhapHangRepository importOrderDetailRepository;
    private final PrebuiltComponentRepository prebuiltComponentRepository;

    public DuLieuThongKe dashboard(int year) {
        LocalDateTime from = LocalDateTime.of(year, 1, 1, 0, 0);
        LocalDateTime to = from.plusYears(1);

        // 1. Doanh thu theo tháng
        BigDecimal[] monthRevenue = new BigDecimal[12];
        Arrays.fill(monthRevenue, BigDecimal.ZERO);
        long soldOrders = 0;
        for (Object[] row : orderRepository.sumRevenueByMonth(SOLD_STATUSES, from, to)) {
            int month = ((Number) row[1]).intValue();
            monthRevenue[month - 1] = toBigDecimal(row[2]);
            soldOrders += ((Number) row[3]).longValue();
        }

        BigDecimal totalRevenue = BigDecimal.ZERO;
        List<Double> monthValues = new ArrayList<>();
        List<String> monthLabels = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            totalRevenue = totalRevenue.add(monthRevenue[i]);
            monthValues.add(monthRevenue[i].doubleValue());
            monthLabels.add("Th" + (i + 1));
        }

        // 2. Giá vốn trung bình của từng sản phẩm
        Map<Long, BigDecimal> avgCost = new HashMap<>();
        for (Object[] row : importOrderDetailRepository.avgImportPriceByProduct()) {
            avgCost.put(((Number) row[0]).longValue(), toBigDecimal(row[1]));
        }

        // 3. Doanh thu, lợi nhuận theo sản phẩm
        List<DoanhSoSanPham> items = new ArrayList<>();
        BigDecimal totalProfit = BigDecimal.ZERO;
        for (Object[] row : orderDetailRepository.sumSalesByProduct(SOLD_STATUSES, from, to)) {
            Long productId = ((Number) row[0]).longValue();
            String name = (String) row[1];
            ProductType type = (ProductType) row[2];
            long qty = ((Number) row[3]).longValue();
            BigDecimal revenue = toBigDecimal(row[4]);

            BigDecimal cost = unitCost(productId, type, avgCost).multiply(BigDecimal.valueOf(qty));
            BigDecimal profit = revenue.subtract(cost);

            totalProfit = totalProfit.add(profit);
            items.add(new DoanhSoSanPham(name, type, qty, revenue, profit));
        }
        items.sort(Comparator.comparingLong(DoanhSoSanPham::getQuantity).reversed());

        List<DoanhSoSanPham> topProducts = new ArrayList<>(items.subList(0, Math.min(TOP_LIMIT, items.size())));
        List<String> topLabels = new ArrayList<>();
        List<Long> topQuantities = new ArrayList<>();
        for (DoanhSoSanPham p : topProducts.subList(0, Math.min(CHART_TOP, topProducts.size()))) {
            topLabels.add(p.getName());
            topQuantities.add(p.getQuantity());
        }

        // 4. Số đơn theo trạng thái
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            statusCounts.put(s.name(), 0L);
        }
        for (Object[] row : orderRepository.countByStatusBetween(from, to)) {
            statusCounts.put(((OrderStatus) row[0]).name(), ((Number) row[1]).longValue());
        }

        return new DuLieuThongKe(year, totalRevenue, totalProfit, soldOrders, statusCounts,
                monthLabels, monthValues, topProducts, topLabels, topQuantities);
    }

    /** Giá vốn 1 đơn vị sản phẩm bán ra. */
    private BigDecimal unitCost(Long productId, ProductType type, Map<Long, BigDecimal> avgCost) {
        if (type == ProductType.PREBUILT_PC) {
            BigDecimal sum = BigDecimal.ZERO;
            for (PrebuiltComponent pc : prebuiltComponentRepository.findByIdPcId(productId)) {
                BigDecimal unit = avgCost.getOrDefault(pc.getComponent().getId(), BigDecimal.ZERO);
                sum = sum.add(unit.multiply(BigDecimal.valueOf(pc.getQuantity())));
            }
            return sum;
        }
        return avgCost.getOrDefault(productId, BigDecimal.ZERO);
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        return BigDecimal.valueOf(((Number) value).doubleValue());
    }
}
