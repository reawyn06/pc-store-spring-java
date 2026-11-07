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
