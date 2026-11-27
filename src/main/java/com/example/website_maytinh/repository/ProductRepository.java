package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.Product;
import com.example.website_maytinh.entity.ProductType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    /** Nạp luôn category để tránh N+1 khi vẽ danh sách. */
    @Override
    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    java.util.Optional<Product> findBySkuIgnoreCase(String sku);

    boolean existsByCategoryId(Integer categoryId);
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    @EntityGraph(attributePaths = "category")
    List<Product> findTop8ByProductTypeOrderByIdDesc(ProductType type);

    @EntityGraph(attributePaths = "category")
    List<Product> findTop4ByCategoryIdAndIdNotOrderByIdDesc(Integer categoryId, Long excludeId);

    // ---- Facet cho bộ lọc động: [attributeId, attributeName, value, số sản phẩm] ----
    String FACET_SELECT = "select pa.attribute.id, pa.attribute.name, pa.attrValue, count(pa) from ProductAttribute pa ";
    String FACET_GROUP = " group by pa.attribute.id, pa.attribute.name, pa.attrValue order by pa.attribute.name, pa.attrValue";

    @Query(FACET_SELECT + "where pa.product.category.id in :catIds" + FACET_GROUP)
    List<Object[]> findFacetsByCategories(@Param("catIds") Collection<Integer> catIds);

    @Query(FACET_SELECT + "where pa.product.productType = :type" + FACET_GROUP)
    List<Object[]> findFacetsByType(@Param("type") ProductType type);

    @Query(FACET_SELECT + FACET_GROUP)
    List<Object[]> findAllFacets();

    List<Product> findByProductType(ProductType type);
    List<Product> findByProductTypeOrderByNameAsc(ProductType type);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id in :ids order by p.id")
    List<Product> lockProducts(@Param("ids") Collection<Long> ids);
    interface StockRow {
        Long getId();
        String getName();
        String getSku();
        Integer getQuantity();
        String getKind();
    }

    @Query(value = "SELECT id, name, sku, stock_quantity AS quantity, product_type AS kind "
            + "FROM products WHERE id IN (:ids) ORDER BY id FOR UPDATE", nativeQuery = true)
    java.util.List<StockRow> lockStockRows(@Param("ids") java.util.Collection<Long> ids);

    /** Atomic guard at the database: a snapshot value can never overwrite stock. */
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true)
    @Query(value = "UPDATE products SET stock_quantity=COALESCE(stock_quantity,0)-:quantity "
            + "WHERE id=:id AND COALESCE(stock_quantity,0)>=:quantity", nativeQuery = true)
    int deductStockIfAvailable(@Param("id") Long id, @Param("quantity") int quantity);

    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true)
    @Query(value = "UPDATE products SET stock_quantity=COALESCE(stock_quantity,0)+:quantity WHERE id=:id", nativeQuery = true)
    int incrementStock(@Param("id") Long id, @Param("quantity") int quantity);
}
