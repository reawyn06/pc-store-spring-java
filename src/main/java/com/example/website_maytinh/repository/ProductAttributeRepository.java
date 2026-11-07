package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.ProductAttribute;
import com.example.website_maytinh.entity.ProductAttributeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProductAttributeRepository extends JpaRepository<ProductAttribute, ProductAttributeId> {

    @Query("select count(pa) from ProductAttribute pa where pa.attribute.id = :attrId")
    long countByAttribute(@Param("attrId") Integer attrId);

    /** [attributeId, số sản phẩm đang dùng] */
    @Query("select pa.attribute.id, count(pa) from ProductAttribute pa group by pa.attribute.id")
    List<Object[]> usageCounts();

    /** [attributeId, value] - gợi ý khi nhập thông số để giá trị luôn thống nhất. */
    @Query("select distinct pa.attribute.id, pa.attrValue from ProductAttribute pa order by pa.attrValue")
    List<Object[]> distinctValues();

    @Query("select pa from ProductAttribute pa join fetch pa.attribute where pa.product.id in :ids")
    List<ProductAttribute> findForProducts(@Param("ids") List<Long> ids);
}
