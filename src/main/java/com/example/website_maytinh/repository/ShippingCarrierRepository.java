package com.example.website_maytinh.repository;

import com.example.website_maytinh.entity.ShippingCarrier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShippingCarrierRepository extends JpaRepository<ShippingCarrier, Long> {
    List<ShippingCarrier> findAllByOrderByNameAsc();
}
