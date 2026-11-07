package com.example.website_maytinh.controller;

import com.example.website_maytinh.dto.ProductFilter;
import com.example.website_maytinh.entity.Category;
import com.example.website_maytinh.entity.Product;
import com.example.website_maytinh.entity.ProductType;
import com.example.website_maytinh.service.CategoryService;
import com.example.website_maytinh.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;

/** Phần hiển thị cho khách: trang chủ, danh sách + bộ lọc, chi tiết sản phẩm. */
@Controller
public class ShopController {

    private final ProductService productService;
    private final CategoryService categoryService;

    public ShopController(ProductService productService, CategoryService categoryService) {
        this.productService = productService;
        this.categoryService = categoryService;
    }

    /** Trang đầy đủ (có sidebar). Khi không có JS, form lọc submit GET thẳng vào đây. */
    @GetMapping("/products")
    public String list(@ModelAttribute("filter") ProductFilter filter, Model model) {
        fill(filter, model, true);
        return "products";
    }

    /** JS gọi endpoint này để chỉ thay phần kết quả (không tải lại cả trang). */
    @GetMapping("/products/fragment")
    public String fragment(@ModelAttribute("filter") ProductFilter filter, Model model) {
        fill(filter, model, false);
        return "fragments/product-results :: results";
    }

    @GetMapping("/products/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Product product = productService.getDetail(id);
        model.addAttribute("product", product);
        model.addAttribute("related", productService.related(product));
        var displaySpecs = product.getAttributes().stream()
                .filter(attribute -> !attribute.getAttribute().getName().startsWith("Thông số giả lập"))
                .filter(attribute -> !attribute.getAttribute().getName().toLowerCase(java.util.Locale.ROOT).contains("demo"))
                .toList();
        var summaryNames = java.util.Set.of("Socket", "Chuẩn RAM", "Dung lượng", "Dung lượng mỗi bộ", "Giao tiếp", "Công suất", "Form factor");
        model.addAttribute("displaySpecs", displaySpecs);
        model.addAttribute("summarySpecs", displaySpecs.stream()
                .filter(attribute -> summaryNames.contains(attribute.getAttribute().getName())).limit(4).toList());
        model.addAttribute("breadcrumb", product.getCategory() == null
                ? java.util.List.<Category>of()
                : categoryService.breadcrumb(product.getCategory().getId()));
        return "product-detail";
    }

    private void fill(ProductFilter filter, Model model, boolean full) {
        model.addAttribute("page", productService.search(filter));
        if (!full) return;
        var facets = productService.facets(filter);
        var quickNames = java.util.Set.of("Hãng", "Thương hiệu", "Socket", "Chuẩn RAM", "Dung lượng", "Dung lượng mỗi bộ", "Giao tiếp", "Công suất");
        model.addAttribute("quickFacets", facets.stream().filter(f -> quickNames.contains(f.getName())).toList());
        var advanced = facets.stream().filter(f -> !quickNames.contains(f.getName())).toList();
        model.addAttribute("advancedFacets", advanced);
        model.addAttribute("advancedFiltersSelected", advanced.stream()
                .anyMatch(f -> filter.getAttrGroups().containsKey(f.getAttributeId())));
        if (filter.getCategoryId() != null) {
            Category current = categoryService.get(filter.getCategoryId());
            model.addAttribute("currentCategory", current);
            model.addAttribute("breadcrumb", categoryService.breadcrumb(current.getId()));
            model.addAttribute("subCategories", current.getChildren());
        } else {
            model.addAttribute("subCategories", categoryService.findRoots());
        }
    }
}
