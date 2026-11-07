package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.ImportOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ImportOrderRepository extends JpaRepository<ImportOrder, Long> {

    List<ImportOrder> findAllByOrderByImportDateDesc();
}
