package com.example.website_maytinh.service;

import com.example.website_maytinh.dto.FacetGroup;
import com.example.website_maytinh.dto.ProductFilter;
import com.example.website_maytinh.dto.ProductForm;
import com.example.website_maytinh.entity.*;
import com.example.website_maytinh.repository.AttributeRepository;
import com.example.website_maytinh.repository.ProductRepository;
import com.example.website_maytinh.spec.ProductSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class ProductService {

    private static final String BRAND_ATTRIBUTE = "Hãng";

    private final ProductRepository productRepository;
    private final AttributeRepository attributeRepository;
    private final CategoryService categoryService;
    private final FileStorageService fileStorage;

    public ProductService(ProductRepository productRepository, AttributeRepository attributeRepository,
                          CategoryService categoryService, FileStorageService fileStorage) {
        this.productRepository = productRepository;
        this.attributeRepository = attributeRepository;
        this.categoryService = categoryService;
        this.fileStorage = fileStorage;
    }

    // ===================== PHÍA KHÁCH HÀNG =====================

    @Transactional(readOnly = true)
    public Page<Product> search(ProductFilter f) {
        Set<Integer> catIds = f.getCategoryId() == null ? null : categoryService.descendantIds(f.getCategoryId());
        Sort sort = switch (f.getSort() == null ? "" : f.getSort()) {
            case "price_asc" -> Sort.by(Sort.Order.asc("price"), Sort.Order.desc("id"));
            case "price_desc" -> Sort.by(Sort.Order.desc("price"), Sort.Order.desc("id"));
            case "name" -> Sort.by(Sort.Order.asc("name"));
            default -> Sort.by(Sort.Order.desc("id"));
        };
        Pageable pageable = PageRequest.of(Math.max(0, f.getPage()), Math.min(Math.max(1, f.getSize()), 48), sort);
        return productRepository.findAll(ProductSpecification.byFilter(f, catIds), pageable);
    }

    /** Các nhóm bộ lọc động theo thông số kỹ thuật, tính trong phạm vi danh mục/loại đang xem. */
    @Transactional(readOnly = true)
    public List<FacetGroup> facets(ProductFilter f) {
        List<Object[]> rows;
        if (f.getCategoryId() != null) {
            rows = productRepository.findFacetsByCategories(categoryService.descendantIds(f.getCategoryId()));
        } else if (f.getType() != null) {
            rows = productRepository.findFacetsByType(f.getType());
        } else {
            rows = productRepository.findAllFacets();
        }
        Map<Integer, FacetGroup> groups = new LinkedHashMap<>();
        for (Object[] r : rows) {
            if (String.valueOf(r[1]).startsWith("Thông số giả lập") || String.valueOf(r[1]).toLowerCase(java.util.Locale.ROOT).contains("demo")) continue;
            FacetGroup g = groups.computeIfAbsent((Integer) r[0], id -> new FacetGroup(id, (String) r[1]));
            g.getValues().add(new FacetGroup.Value((String) r[2], (Long) r[3]));
        }
        List<FacetGroup> result = new ArrayList<>(groups.values());
        // "Hãng" luôn đứng đầu, còn lại theo tên
        result.sort(Comparator.comparing((FacetGroup g) -> !BRAND_ATTRIBUTE.equalsIgnoreCase(g.getName()))
                .thenComparing(FacetGroup::getName));
        return result;
    }

    @Transactional(readOnly = true)
    public Product getDetail(Long id) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        p.getAttributes().size(); // nạp thông số kỹ thuật
        return p;
    }

    @Transactional(readOnly = true)
    public List<Product> latest(ProductType type) {
        return productRepository.findTop8ByProductTypeOrderByIdDesc(type);
    }

    @Transactional(readOnly = true)
    public List<Product> related(Product p) {
        if (p.getCategory() == null) return List.of();
        return productRepository.findTop4ByCategoryIdAndIdNotOrderByIdDesc(p.getCategory().getId(), p.getId());
    }

    // ===================== PHÍA ADMIN =====================

    @Transactional(readOnly = true)
    public ProductForm toForm(Long id) {
        Product p = getDetail(id);
        ProductForm f = new ProductForm();
        f.setId(p.getId());
        f.setSku(p.getSku());
        f.setName(p.getName());
        f.setPrice(p.getPrice());
        f.setStockQuantity(p.getStockQuantity());
        f.setProductType(p.getProductType());
        f.setCategoryId(p.getCategory() == null ? null : p.getCategory().getId());
        f.setThumbnail(p.getThumbnail());
        for (ProductAttribute pa : p.getAttributes()) {
            f.getAttrValues().put(pa.getAttribute().getId(), pa.getAttrValue());
        }
        return f;
    }

    @Transactional(readOnly = true)
    public boolean isSkuTaken(String sku, Long excludeId) {
        if (sku == null) return false;
        return excludeId == null
                ? productRepository.existsBySkuIgnoreCase(sku.trim())
                : productRepository.existsBySkuIgnoreCaseAndIdNot(sku.trim(), excludeId);
    }

    @Transactional
    public Product save(ProductForm form, MultipartFile thumbnailFile) {
        Product p = form.getId() == null ? new Product() : getDetail(form.getId());
        p.setSku(form.getSku().trim());
        p.setName(form.getName().trim());
        p.setPrice(form.getPrice());
        p.setStockQuantity(form.getStockQuantity());
        p.setProductType(form.getProductType());
        p.setCategory(categoryService.get(form.getCategoryId()));

        if (thumbnailFile != null && !thumbnailFile.isEmpty()) {
            String old = p.getThumbnail();
            p.setThumbnail(fileStorage.saveProductImage(thumbnailFile));
            fileStorage.deleteQuietly(old);
        }
        syncAttributes(p, form.getAttrValues());
        return productRepository.save(p);
    }

    /** Cập nhật tại chỗ: sửa giá trị cũ, thêm mới, xóa thuộc tính bị để trống (tránh xung đột khóa chính). */
    private void syncAttributes(Product p, Map<Integer, String> submitted) {
        Map<Integer, String> wanted = new LinkedHashMap<>();
        if (submitted != null) {
            submitted.forEach((id, v) -> {
                if (id != null && v != null && !v.isBlank()) wanted.put(id, v.trim());
            });
        }
        p.getAttributes().removeIf(pa -> !wanted.containsKey(pa.getAttribute().getId()));

        Map<Integer, ProductAttribute> existing = new HashMap<>();
        for (ProductAttribute pa : p.getAttributes()) existing.put(pa.getAttribute().getId(), pa);

        for (Map.Entry<Integer, String> e : wanted.entrySet()) {
            ProductAttribute pa = existing.get(e.getKey());
            if (pa != null) {
                pa.setAttrValue(e.getValue());
            } else {
                Attribute attr = attributeRepository.findById(e.getKey()).orElse(null);
                if (attr != null) p.getAttributes().add(new ProductAttribute(p, attr, e.getValue()));
            }
        }
    }

    /** Ném DataIntegrityViolationException nếu sản phẩm đã nằm trong đơn hàng/phiếu nhập (FK). */
    @Transactional
    public void delete(Long id) {
        Product p = getDetail(id);
        String thumb = p.getThumbnail();
        productRepository.delete(p);
        productRepository.flush();
        fileStorage.deleteQuietly(thumb);
    }
}
