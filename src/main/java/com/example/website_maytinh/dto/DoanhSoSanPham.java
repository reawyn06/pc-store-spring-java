package com.example.website_maytinh.dto;

import com.example.website_maytinh.entity.ProductType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

/** Doanh số của 1 sản phẩm trong khoảng thời gian thống kê. */
@Getter
@AllArgsConstructor
public class DoanhSoSanPham {
    private final String name;
    private final ProductType type;
    private final long quantity;
    private final BigDecimal revenue;
    private final BigDecimal profit;
}
