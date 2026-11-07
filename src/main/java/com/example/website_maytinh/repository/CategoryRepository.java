package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Integer> {
    List<Category> findByParentIsNullOrderByNameAsc();
    boolean existsByParentId(Integer parentId);
}
