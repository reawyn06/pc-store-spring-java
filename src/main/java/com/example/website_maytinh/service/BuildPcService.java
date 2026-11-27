package com.example.website_maytinh.service;

import com.example.website_maytinh.dto.BuildPcDto.*;
import com.example.website_maytinh.entity.*;
import com.example.website_maytinh.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BuildPcService {
    private static final BigDecimal BUDGET_RANGE = BigDecimal.valueOf(5_000_000);
    private final ProductRepository products;
    private final ProductAttributeRepository attributes;

    public List<Component> catalog() {
        return map(products.findByProductType(ProductType.COMPONENT).stream()
            .filter(p -> p.getCategory()!=null && BuildPcCatalogPolicy.selectable(p.getCategory().getId())).toList());
    }

    public List<Candidate> candidates(Integer categoryId, Request request) {
        if(categoryId==null || !BuildPcCatalogPolicy.selectable(categoryId))
            throw new IllegalArgumentException("Nhóm linh kiện không hợp lệ.");
        Quote current=quote(request);
        List<Candidate> result=new ArrayList<>();
        for(Component candidate:catalog()) {
            if(!categoryId.equals(candidate.categoryId()))continue;
            List<Check> newErrors=BuildPcRules.newErrors(current.lines(),candidate);
            result.add(new Candidate(candidate.id(),!newErrors.isEmpty(),newErrors));
        }
        return result;
    }

    public Quote recommend(BigDecimal budget, List<Long> previous) {
        if (budget.signum() <= 0 || budget.compareTo(BigDecimal.valueOf(1_000_000_000L)) > 0) {
            throw new IllegalArgumentException("Ngân sách phải lớn hơn 0 và tối đa 1 tỷ đồng.");
        }
        if (previous.size() > BuildPcCatalogPolicy.MAX_GROUPS) {
            throw new IllegalArgumentException("Danh sách linh kiện hiện tại vượt quá số nhóm được hỗ trợ.");
        }
        Set<Long> excludedBuild = Set.copyOf(previous);
        BigDecimal minimumBudget = budget.subtract(BUDGET_RANGE).max(BigDecimal.ZERO);
        Map<Integer, List<Component>> groups = new HashMap<>();
        catalog().stream().filter(p -> p.stock() > 0 && p.price() != null && p.price().signum() > 0)
                .filter(p -> p.price().compareTo(budget) <= 0)
                .forEach(p -> groups.computeIfAbsent(p.categoryId(), ignored -> new ArrayList<>()).add(p));
        groups.values().forEach(Collections::shuffle);
        List<Component> storage = joined(groups, 11, 12);
        List<Component> cooling = joined(groups, 15, 16);
        if (storage.isEmpty() || List.of(7, 8, 10, 13, 14).stream().anyMatch(id -> !groups.containsKey(id))) {
            throw new IllegalArgumentException("Kho hiện thiếu nhóm linh kiện cần thiết để dựng một bộ PC.");
        }

        SearchBudget search = new SearchBudget();
        for (Component cpu : groups.get(7)) {
            if (search.totalRemaining == 0) break;
            search.cpuRemaining = 6_000;
            var graphics = new ArrayList<>(groups.getOrDefault(9, List.of()));
            if (yes(cpu, "Đồ họa tích hợp")) graphics.add(0, null);
            var coolers = new ArrayList<>(cooling);
            if (yes(cpu, "Kèm tản nhiệt")) coolers.add(0, null);
            Collections.shuffle(graphics);
            Collections.shuffle(coolers);
            List<List<Component>> slots = List.of(graphics, groups.get(8), groups.get(13),
                    groups.get(10), groups.get(14), coolers, storage);
            if (slots.stream().anyMatch(List::isEmpty)) continue;
            PriceRange[] ranges = remainingPriceRanges(slots);
            List<Line> lines = new ArrayList<>();
            lines.add(new Line(cpu, 1, cpu.price()));
            Quote result = findBuild(slots, ranges, 0, lines, cpu.price(),
                    new PriceRange(minimumBudget, budget), excludedBuild, search);
            if (result != null) return result;
        }
        throw new IllegalArgumentException(search.truncated
                ? "Chưa tìm được cấu hình trong giới hạn tìm kiếm. Hãy thử ngân sách khác hoặc chọn linh kiện thủ công."
                : excludedBuild.isEmpty()
                    ? "Không có cấu hình phù hợp trong khoảng ngân sách đã chọn."
                    : "Không có cấu hình khác phù hợp trong khoảng ngân sách đã chọn.");
    }

    private List<Component> joined(Map<Integer, List<Component>> groups, int first, int second) {
        return java.util.stream.Stream.concat(groups.getOrDefault(first, List.of()).stream(),
                groups.getOrDefault(second, List.of()).stream())
                .toList();
    }

    private boolean yes(Component component, String spec) {
        return Set.of("có", "yes", "true", "1").contains(
                component.specs().getOrDefault(spec, "").strip().toLowerCase(Locale.ROOT));
    }

    private record PriceRange(BigDecimal minimum, BigDecimal maximum) {
        boolean canReach(PriceRange target, BigDecimal spent) {
            return spent.add(minimum).compareTo(target.maximum) <= 0
                    && spent.add(maximum).compareTo(target.minimum) >= 0;
        }
    }

    private static final class SearchBudget {
        private int totalRemaining = 120_000;
        private int cpuRemaining;
        private boolean truncated;

        private boolean takeStep() {
            if (totalRemaining == 0 || cpuRemaining == 0) {
                truncated = true;
                return false;
            }
            totalRemaining--;
            cpuRemaining--;
            return true;
        }
    }

    private PriceRange[] remainingPriceRanges(List<List<Component>> slots) {
        PriceRange[] ranges = new PriceRange[slots.size() + 1];
        ranges[slots.size()] = new PriceRange(BigDecimal.ZERO, BigDecimal.ZERO);
        for (int stage = slots.size() - 1; stage >= 0; stage--) {
            var prices = slots.get(stage).stream().map(this::priceOf).toList();
            var next = ranges[stage + 1];
            ranges[stage] = new PriceRange(next.minimum.add(Collections.min(prices)),
                    next.maximum.add(Collections.max(prices)));
        }
        return ranges;
    }

    private BigDecimal priceOf(Component component) {
        return component == null ? BigDecimal.ZERO : component.price();
    }

    private Quote findBuild(List<List<Component>> slots, PriceRange[] ranges, int stage,
                            List<Line> lines, BigDecimal spent, PriceRange target,
                            Set<Long> excludedBuild, SearchBudget search) {
        if (!ranges[stage].canReach(target, spent)) return null;
        if (stage == slots.size()) {
            if (lines.size() == excludedBuild.size()
                    && lines.stream().allMatch(line -> excludedBuild.contains(line.product().id()))) return null;
            return BuildPcRules.evaluate(List.copyOf(lines));
        }
        for (Component part : slots.get(stage)) {
            BigDecimal price = priceOf(part);
            BigDecimal total = spent.add(price);
            if (!ranges[stage + 1].canReach(target, total)) continue;
            if (!search.takeStep()) break;
            if (part != null) lines.add(new Line(part, 1, price));
            Quote result = BuildPcRules.evaluate(lines).hasErrors() ? null :
                    findBuild(slots, ranges, stage + 1, lines, total, target, excludedBuild, search);
            if (part != null) lines.remove(lines.size() - 1);
            if (result != null) return result;
        }
        return null;
    }

    private List<Component> map(List<Product> list) {
        Map<Long,Map<String,String>> specs = new HashMap<>();
        if (!list.isEmpty()) for (ProductAttribute a : attributes.findForProducts(list.stream().map(Product::getId).toList()))
            specs.computeIfAbsent(a.getProduct().getId(), k -> new LinkedHashMap<>()).put(a.getAttribute().getName(),a.getAttrValue());
        return list.stream().map(p -> new Component(p.getId(),p.getCategory().getId(),p.getName(),p.getSku(),
            p.getPrice(), p.getStockQuantity()==null?0:p.getStockQuantity(),p.getThumbnail(),specs.getOrDefault(p.getId(),Map.of()))).toList();
    }

    public Quote quote(Request request) {
        if(request==null || request.items()==null || request.items().size()>BuildPcCatalogPolicy.MAX_GROUPS)
            throw new IllegalArgumentException("Cấu hình chỉ được có tối đa 19 nhóm sản phẩm (10 nhóm chính và 9 nhóm bổ sung).");
        Set<Long> ids=new HashSet<>();
        for(Item i:request.items()) if(i==null || i.productId()==null || i.quantity()<1 || i.quantity()>99 || !ids.add(i.productId()))
            throw new IllegalArgumentException("Linh kiện bị trùng hoặc số lượng không hợp lệ (1–99).");
        Map<Long,Component> found=new HashMap<>();
        List<Product> selected=products.findAllById(ids);
        if(selected.stream().anyMatch(p->p.getCategory()==null || p.getProductType()!=ProductType.COMPONENT))
            throw new IllegalArgumentException("Chỉ được chọn linh kiện rời có danh mục hợp lệ.");
        for(Component c:map(selected)) found.put(c.id(),c);
        List<Line> lines=new ArrayList<>(); Set<Integer> categories=new HashSet<>();
        for(Item i:request.items()) {
            Component c=found.get(i.productId());
            if(c==null || !BuildPcCatalogPolicy.selectable(c.categoryId()) || !categories.add(c.categoryId()))
                throw new IllegalArgumentException("Linh kiện không tồn tại hoặc nhóm linh kiện bị trùng.");
            if(!BuildPcCatalogPolicy.multiple(c.categoryId()) && i.quantity()!=1)
                throw new IllegalArgumentException("Nhóm linh kiện này chỉ được chọn số lượng 1.");
            lines.add(new Line(c,i.quantity(),c.price().multiply(BigDecimal.valueOf(i.quantity()))));
        }
        return BuildPcRules.evaluate(lines);
    }

}
