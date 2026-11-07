package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.Attribute;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AttributeRepository extends JpaRepository<Attribute, Integer> {
    List<Attribute> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Integer id);
}
