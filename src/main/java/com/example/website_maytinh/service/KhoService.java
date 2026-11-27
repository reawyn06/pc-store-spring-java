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
import com.example.website_maytinh.repository.ProductRepository.StockRow;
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

    private final ProductRepository productRepository;
    private final PrebuiltComponentRepository prebuiltComponentRepository;
    private final ImportOrderRepository importOrderRepository;
    private final SupplierRepository supplierRepository;

    /** Trừ tồn kho cho toàn bộ đơn. Kiểm tra đủ hàng trước, nếu thiếu thì không trừ gì cả. */
    record Deduction(String shortage, Map<Long, StockRow> products) {}

    Deduction deductForOrder(Map<Long, Integer> need) {
        Map<Long, StockRow> products = loadProducts(need);

        // 1. Kiểm tra đủ tồn kho cho tất cả linh kiện trước
        for (Map.Entry<Long, Integer> e : need.entrySet()) {
            StockRow p = products.get(e.getKey());
            int stock = nz(p.getQuantity());
            if (stock < e.getValue()) {
                return new Deduction(shortageMessage(p, stock, e.getValue()), Map.of());
            }
        }
        // 2. Trừ kho
        for (Map.Entry<Long, Integer> e : need.entrySet()) {
            StockRow p = products.get(e.getKey());
            if (productRepository.deductStockIfAvailable(p.getId(), e.getValue()) != 1) {
                throw new IllegalStateException("Không đủ tồn kho cho \"" + p.getName() + "\".");
            }
        }
        return new Deduction(null, products);
    }

    private String shortageMessage(StockRow product, int stock, int quantity) {
        return "Không đủ tồn kho cho " + product.getName() + " (còn " + stock + ", cần " + quantity + ").";
    }

    String competingShortage(Order order, Map<Long, Integer> deducted, Map<Long, StockRow> products) {
        Map<Long, Integer> need = requirementsOf(order.getOrderDetails());
        need.keySet().retainAll(deducted.keySet());
        for (var entry : need.entrySet()) {
            StockRow product = products.get(entry.getKey());
            int previous = nz(product.getQuantity());
            int stock = previous - deducted.get(entry.getKey());
            int quantity = entry.getValue();
            if (stock < quantity && previous >= quantity) {
                return shortageMessage(product, stock, quantity);
            }
        }
        return null;
    }

    /** Hoàn lại tồn kho khi đơn đã trừ kho bị hủy. */
    public void restoreForOrder(Order order) {
        Map<Long, Integer> need = requirementsOf(order.getOrderDetails());
        loadProducts(need);
        for (Map.Entry<Long, Integer> e : need.entrySet()) {
            if (productRepository.incrementStock(e.getKey(), e.getValue()) != 1) {
                throw new IllegalStateException("Sản phẩm không còn tồn tại.");
            }
        }
    }

    /** Cộng tồn kho theo phiếu nhập. */
    private void increaseForImport(ImportOrder importOrder) {
        Map<Long, Integer> add = new LinkedHashMap<>();
        for (ImportOrderDetail d : importOrder.getImportOrderDetails()) {
            if (d.getQuantity() == null || d.getQuantity() <= 0) {
                throw new IllegalStateException("Phiếu có số lượng sản phẩm không hợp lệ.");
            }
            try {
                add.merge(d.getProduct().getId(), d.getQuantity(), Math::addExact);
            } catch (ArithmeticException overflow) {
                throw new IllegalStateException("Tổng số lượng của một sản phẩm vượt giới hạn.");
            }
        }
        Map<Long, StockRow> products = loadProducts(add);
        for (Map.Entry<Long, Integer> e : add.entrySet()) {
            StockRow product = products.get(e.getKey());
            if (!ProductType.COMPONENT.name().equals(product.getKind())) {
                throw new IllegalStateException("Sản phẩm không còn là linh kiện nhập kho: " + product.getSku());
            }
            if ((long) nz(product.getQuantity()) + e.getValue() > Integer.MAX_VALUE) {
                throw new IllegalStateException("Tồn kho vượt giới hạn cho " + product.getSku());
            }
        }
        for (Map.Entry<Long, Integer> e : add.entrySet()) {
            if (productRepository.incrementStock(e.getKey(), e.getValue()) != 1) {
                throw new IllegalStateException("Sản phẩm không còn tồn tại.");
            }
        }
    }

    /**
     * Tính số lượng linh kiện cần dùng cho các dòng trong đơn.
     * Key = id linh kiện, Value = số lượng cần trừ.
     */
    Map<Long, Integer> requirementsOf(List<OrderDetail> details) {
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

    private Map<Long, StockRow> loadProducts(Map<Long, ?> keys) {
        Map<Long, StockRow> map = new HashMap<>();
        if (keys.isEmpty()) return map;
        for (StockRow p : productRepository.lockStockRows(keys.keySet())) {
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

        return importOrderRepository.save(importOrder);
    }

    public boolean receiveImport(Long id) {
        ImportOrder receipt = importOrderRepository.lockImport(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu nhập."));
        if (importOrderRepository.isReceivedWithLock(id) != 0) return false;
        if (receipt.getImportOrderDetails().isEmpty()) {
            throw new IllegalStateException("Phiếu nhập chưa có sản phẩm.");
        }
        increaseForImport(receipt);
        receipt.setReceivedAt(java.time.LocalDateTime.now());
        return true;
    }
}
