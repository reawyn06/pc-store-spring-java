package com.example.website_maytinh.spec;

import com.example.website_maytinh.dto.ProductFilter;
import com.example.website_maytinh.entity.Product;
import com.example.website_maytinh.entity.ProductAttribute;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Câu query lọc sản phẩm theo giá, danh mục, từ khóa và thông số kỹ thuật (EAV).
 * Mỗi nhóm thuộc tính là một EXISTS subquery trên product_attributes, tương đương SQL:
 *
 *   SELECT p.* FROM products p
 *   WHERE p.category_id IN (...)
 *     AND p.price BETWEEN :min AND :max
 *     AND EXISTS (SELECT 1 FROM product_attributes pa
 *                 WHERE pa.product_id = p.id AND pa.attribute_id = :attrId AND pa.value IN (:values))
 *     AND EXISTS (...)   -- mỗi thuộc tính một EXISTS => AND giữa các thuộc tính, OR giữa các giá trị
 */
public final class ProductSpecification {

    private ProductSpecification() {}

    public static Specification<Product> byFilter(ProductFilter f, Collection<Integer> categoryIds) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();

            if (categoryIds != null && !categoryIds.isEmpty()) {
                ps.add(root.get("category").get("id").in(categoryIds));
            }
            if (f.getType() != null) {
                ps.add(cb.equal(root.get("productType"), f.getType()));
            }
            if (f.getQ() != null && !f.getQ().isBlank()) {
                String like = "%" + f.getQ().trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("sku")), like)));
            }
            if (f.getMinPrice() != null) {
                ps.add(cb.greaterThanOrEqualTo(root.get("price"), f.getMinPrice()));
            }
            if (f.getMaxPrice() != null) {
                ps.add(cb.lessThanOrEqualTo(root.get("price"), f.getMaxPrice()));
            }
            if (Boolean.TRUE.equals(f.getInStock())) {
                ps.add(cb.greaterThan(root.<Integer>get("stockQuantity"), 0));
            }
            for (Map.Entry<Integer, List<String>> e : f.getAttrGroups().entrySet()) {
                Subquery<Integer> sq = query.subquery(Integer.class);
                Root<ProductAttribute> pa = sq.from(ProductAttribute.class);
                sq.select(cb.literal(1)).where(
                        cb.equal(pa.get("product"), root),
                        cb.equal(pa.get("attribute").get("id"), e.getKey()),
                        pa.get("attrValue").in(e.getValue()));
                ps.add(cb.exists(sq));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
