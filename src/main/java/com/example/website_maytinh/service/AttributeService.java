package com.example.website_maytinh.service;

import com.example.website_maytinh.entity.Attribute;
import com.example.website_maytinh.repository.AttributeRepository;
import com.example.website_maytinh.repository.ProductAttributeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class AttributeService {

    private final AttributeRepository attributeRepository;
    private final ProductAttributeRepository productAttributeRepository;

    public AttributeService(AttributeRepository attributeRepository,
                            ProductAttributeRepository productAttributeRepository) {
        this.attributeRepository = attributeRepository;
        this.productAttributeRepository = productAttributeRepository;
    }

    @Transactional(readOnly = true)
    public List<Attribute> findAll() {
        return attributeRepository.findAllByOrderByNameAsc();
    }

    /** attributeId -> số sản phẩm đang dùng thuộc tính đó. */
    @Transactional(readOnly = true)
    public Map<Integer, Long> usageCounts() {
        Map<Integer, Long> map = new HashMap<>();
        for (Object[] r : productAttributeRepository.usageCounts()) map.put((Integer) r[0], (Long) r[1]);
        return map;
    }

    /** attributeId -> các giá trị đã có (để gợi ý trong form nhập sản phẩm). */
    @Transactional(readOnly = true)
    public Map<Integer, List<String>> valueSuggestions() {
        Map<Integer, List<String>> map = new HashMap<>();
        for (Object[] r : productAttributeRepository.distinctValues()) {
            map.computeIfAbsent((Integer) r[0], k -> new ArrayList<>()).add((String) r[1]);
        }
        return map;
    }

    @Transactional
    public void save(Integer id, String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tên thuộc tính không được để trống");
        if (name.trim().length() > 100) throw new IllegalArgumentException("Tên thuộc tính tối đa 100 ký tự");
        String n = name.trim();
        boolean dup = id == null
                ? attributeRepository.existsByNameIgnoreCase(n)
                : attributeRepository.existsByNameIgnoreCaseAndIdNot(n, id);
        if (dup) throw new IllegalArgumentException("Thuộc tính \"" + n + "\" đã tồn tại");
        Attribute a = id == null ? new Attribute() : attributeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thuộc tính"));
        a.setName(n);
        attributeRepository.save(a);
    }

    @Transactional
    public void delete(Integer id) {
        if (productAttributeRepository.countByAttribute(id) > 0) {
            throw new IllegalStateException("Thuộc tính đang được dùng bởi sản phẩm, không thể xóa");
        }
        attributeRepository.deleteById(id);
    }
}
