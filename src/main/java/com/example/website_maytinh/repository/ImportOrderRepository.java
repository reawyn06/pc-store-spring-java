package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.ImportOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ImportOrderRepository extends JpaRepository<ImportOrder, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select i from ImportOrder i where i.id = :id")
    java.util.Optional<ImportOrder> lockImport(@org.springframework.data.repository.query.Param("id") Long id);

    @org.springframework.data.jpa.repository.Query(value =
            "SELECT CASE WHEN received_at IS NULL THEN 0 ELSE 1 END FROM import_orders WHERE id = :id FOR UPDATE",
            nativeQuery = true)
    int isReceivedWithLock(@org.springframework.data.repository.query.Param("id") Long id);


    List<ImportOrder> findAllByOrderByImportDateDesc();
}
