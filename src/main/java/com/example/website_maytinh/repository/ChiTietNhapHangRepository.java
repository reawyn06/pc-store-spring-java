package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.ImportOrderDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChiTietNhapHangRepository extends JpaRepository<ImportOrderDetail, Long> {

    // Giá nhập trung bình của từng sản phẩm. Kết quả: [product_id, giá nhập TB]
    @Query("SELECT d.product.id, AVG(d.importPrice) FROM ImportOrderDetail d GROUP BY d.product.id")
    List<Object[]> avgImportPriceByProduct();
}
