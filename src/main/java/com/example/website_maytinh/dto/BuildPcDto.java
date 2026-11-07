package com.example.website_maytinh.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class BuildPcDto {
    private BuildPcDto() {}
    public record Item(Long productId, int quantity) {}
    public record Request(List<Item> items) {}
    public record Component(Long id, Integer categoryId, String name, String sku,
                            BigDecimal price, int stock, String thumbnail, Map<String,String> specs) {}
    public record Candidate(Long productId, boolean incompatible, List<Check> issues) {}
    public record Line(Component product, int quantity, BigDecimal subtotal) {}
    public record Check(String level, String message) {}
    public record Quote(List<Line> lines, BigDecimal total, List<Check> checks,
                        Integer recommendedWatts, boolean hasErrors) {}
}
