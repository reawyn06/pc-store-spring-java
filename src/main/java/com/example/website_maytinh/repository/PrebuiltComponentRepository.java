package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.PrebuiltComponent;
import com.example.website_maytinh.entity.PrebuiltComponentId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrebuiltComponentRepository extends JpaRepository<PrebuiltComponent, PrebuiltComponentId> {

    List<PrebuiltComponent> findByIdPcId(Long pcId);
}