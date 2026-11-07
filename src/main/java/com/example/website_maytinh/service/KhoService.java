package com.example.website_maytinh.service;

import com.example.website_maytinh.entity.ImportOrder;
import com.example.website_maytinh.entity.ImportOrderDetail;
import com.example.website_maytinh.entity.Order;
import com.example.website_maytinh.entity.OrderDetail;
import com.example.website_maytinh.entity.PrebuiltComponent;
import com.example.website_maytinh.entity.Product;
import com.example.website_maytinh.entity.ProductType;
import com.example.website_maytinh.entity.Supplier;
import com.example.website_maytinh.entity.User;
import com.example.website_maytinh.repository.ImportOrderRepository;
import com.example.website_maytinh.repository.SupplierRepository;
import com.example.website_maytinh.repository.PrebuiltComponentRepository;
import com.example.website_maytinh.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Quản lý kho và phiếu nhập hàng (Module 5).
 * - Trừ kho khi đơn được xác nhận (linh kiện lẻ trừ trực tiếp; PC ráp sẵn trừ theo cấu thành prebuilt_components).
 * - Hoàn kho khi đơn đã trừ bị hủy.
 * - Lập phiếu nhập hàng và cộng kho khi nhập.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class KhoService {

    private final jakarta.persistence.EntityManager entityManager;
    private final ProductRepository productRepository;
    private final PrebuiltComponentRepository prebuiltComponentRepository;
    private final ImportOrderRepository importOrderRepository;
    private final SupplierRepository supplierRepository;

    /** Trừ tồn kho cho toàn bộ đơn. Kiểm tra đủ hàng trước, nếu thiếu thì không trừ gì cả. */
    public void deductForOrder(Order order) {
        Map<Long, Integer> need = requirementsOf(order.getOrderDetails());
        Map<Long, Product> products = loadProducts(need);

        // 1. Kiểm tra đủ tồn kho cho tất cả linh kiện trước
        for (Map.Entry<Long, Integer> e : need.entrySet()) {
            Product p = products.get(e.getKey());
            int stock = nz(p.getStockQuantity());
            if (stock < e.getValue()) {
                throw new IllegalStateException("Không đủ tồn kho cho \"" + p.getName()
                        + "\" (còn " + stock + ", cần " + e.getValue() + ").");
            }
        }
        // 2. Trừ kho
        for (Map.Entry<Long, Integer> e : need.entrySet()) {
            Product p = products.get(e.getKey());
            if (productRepository.deductStockIfAvailable(p.getId(), e.getValue()) != 1) {
                throw new IllegalStateException("Không đủ tồn kho cho \"" + p.getName() + "\".");
            }
            entityManager.refresh(p, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        }
    }

    /** Hoàn lại tồn kho khi đơn đã trừ kho bị hủy. */
    public void restoreForOrder(Order order) {
        Map<Long, Integer> need = requirementsOf(order.getOrderDetails());
        Map<Long, Product> products = loadProducts(need);
        for (Map.Entry<Long, Integer> e : need.entrySet()) {
            Product p = products.get(e.getKey());
            if (productRepository.incrementStock(p.getId(), e.getValue()) != 1) {
                throw new IllegalStateException("Sản phẩm không còn tồn tại.");
            }
            entityManager.refresh(p, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        }
    }

    /** Cộng tồn kho theo phiếu nhập. */
    public void increaseForImport(ImportOrder importOrder) {
        if (importOrder.getImportOrderDetails() == null) return;
        Map<Long, Integer> add = new LinkedHashMap<>();
        for (ImportOrderDetail d : importOrder.getImportOrderDetails()) {
            add.merge(d.getProduct().getId(), d.getQuantity(), Integer::sum);
        }
        Map<Long, Product> products = loadProducts(add);
        for (Map.Entry<Long, Integer> e : add.entrySet()) {
            Product p = products.get(e.getKey());
            if (productRepository.incrementStock(p.getId(), e.getValue()) != 1) {
                throw new IllegalStateException("Sản phẩm không còn tồn tại.");
            }
            entityManager.refresh(p, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        }
    }

    /**
     * Tính số lượng linh kiện cần dùng cho các dòng trong đơn.
     * Key = id linh kiện, Value = số lượng cần trừ.
     */
    private Map<Long, Integer> requirementsOf(List<OrderDetail> details) {
        Map<Long, Integer> need = new LinkedHashMap<>();
        if (details == null) return need;

        for (OrderDetail d : details) {
            Product p = d.getProduct();
            int qty = d.getQuantity();
            if (p.getProductType() == ProductType.PREBUILT_PC) {
                // PC ráp sẵn: trừ từng linh kiện theo cấu thành (ví dụ 2 thanh RAM)
                var components = prebuiltComponentRepository.findByIdPcId(p.getId());
                if (components.isEmpty()) need.merge(p.getId(), qty, Integer::sum);
                for (PrebuiltComponent pc : components) {
                    need.merge(pc.getComponent().getId(), pc.getQuantity() * qty, Integer::sum);
                }
            } else {
                need.merge(p.getId(), qty, Integer::sum);
            }
        }
        return need;
    }

    private Map<Long, Product> loadProducts(Map<Long, ?> keys) {
        Map<Long, Product> map = new HashMap<>();
        for (Product p : productRepository.lockProducts(keys.keySet())) {
            // Refresh with a locking read: a plain refresh may use the transaction's older snapshot.
            entityManager.refresh(p, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            map.put(p.getId(), p);
        }
        if (map.size() != keys.size()) {
            throw new IllegalStateException("Một sản phẩm trong đơn không còn tồn tại.");
        }
        return map;
    }

    private int nz(Integer value) {
        return value == null ? 0 : value;
    }

    public ImportOrder createImport(User user,
                                    Integer supplierId,
                                    String note,
                                    List<Long> productIds,
                                    List<Integer> quantities,
                                    List<BigDecimal> importPrices) {

        if (productIds == null || productIds.isEmpty()) {
            throw new IllegalArgumentException("Phiếu nhập chưa có linh kiện nào.");
        }
        if (quantities == null || importPrices == null
                || quantities.size() != productIds.size() || importPrices.size() != productIds.size()) {
            throw new IllegalArgumentException("Dữ liệu các dòng nhập không hợp lệ.");
        }

        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new IllegalArgumentException("Nhà cung cấp không tồn tại."));

        ImportOrder importOrder = new ImportOrder();
        importOrder.setSupplier(supplier);
        importOrder.setUser(user);
        importOrder.setNote(note == null || note.isBlank() ? null : note.trim());

        List<ImportOrderDetail> details = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < productIds.size(); i++) {
            final int lineNumber = i + 1; // biến final để dùng được trong lambda
            Long productId = productIds.get(i);
            Integer qty = quantities.get(i);
            BigDecimal price = importPrices.get(i);

            if (productId == null) throw new IllegalArgumentException("Dòng " + lineNumber + " chưa chọn linh kiện.");
            if (qty == null || qty <= 0) throw new IllegalArgumentException("Dòng " + lineNumber + ": số lượng phải lớn hơn 0.");
            if (price == null || price.signum() < 0) throw new IllegalArgumentException("Dòng " + lineNumber + ": giá nhập không hợp lệ.");

            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Dòng " + lineNumber + ": sản phẩm không tồn tại."));
            if (product.getProductType() == ProductType.PREBUILT_PC) {
                throw new IllegalArgumentException("Chỉ được nhập linh kiện lẻ, không nhập PC ráp sẵn (\""
                        + product.getName() + "\").");
            }

            ImportOrderDetail detail = new ImportOrderDetail();
            detail.setImportOrder(importOrder);
            detail.setProduct(product);
            detail.setQuantity(qty);
            detail.setImportPrice(price);
            details.add(detail);

            total = total.add(price.multiply(BigDecimal.valueOf(qty)));
        }

        importOrder.setImportOrderDetails(details);
        importOrder.setTotalAmount(total);

        ImportOrder saved = importOrderRepository.save(importOrder);
        increaseForImport(saved);
        return saved;
    }
}
