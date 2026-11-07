package com.example.website_maytinh.controller;

import com.example.website_maytinh.dto.ProductFilter;
import com.example.website_maytinh.dto.ProductForm;
import com.example.website_maytinh.entity.ProductType;
import com.example.website_maytinh.service.AttributeService;
import com.example.website_maytinh.service.CategoryService;
import com.example.website_maytinh.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Quản lý sản phẩm (Admin). Việc bảo vệ /admin/** bằng ROLE_ADMIN thuộc Module 1 (Spring Security).
 */
@Controller
@RequestMapping("/admin/products")
public class AdminProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final AttributeService attributeService;

    public AdminProductController(ProductService productService, CategoryService categoryService,
                                  AttributeService attributeService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.attributeService = attributeService;
    }

    @GetMapping
    public String list(@ModelAttribute("filter") ProductFilter filter, Model model) {
        filter.setSize(10);
        model.addAttribute("page", productService.search(filter));
        model.addAttribute("types", ProductType.values());
        model.addAttribute("categoryRows", categoryService.flatTree());
        return "admin/product-list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        populateForm(model, new ProductForm());
        return "admin/product-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        populateForm(model, productService.toForm(id));
        return "admin/product-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") ProductForm form, BindingResult result,
                       @RequestParam(value = "thumbnailFile", required = false) MultipartFile thumbnailFile,
                       Model model, RedirectAttributes ra) {
        if (!result.hasFieldErrors("sku") && productService.isSkuTaken(form.getSku(), form.getId())) {
            result.rejectValue("sku", "duplicate", "SKU này đã tồn tại");
        }
        if (!result.hasErrors()) {
            try {
                productService.save(form, thumbnailFile);
                ra.addFlashAttribute("success", "Đã lưu sản phẩm \"" + form.getName() + "\"");
                return "redirect:/admin/products";
            } catch (IllegalArgumentException e) {
                result.reject("upload", e.getMessage());
            }
        }
        // giữ lại ảnh hiện tại khi form báo lỗi
        if (form.getId() != null && form.getThumbnail() == null) {
            form.setThumbnail(productService.toForm(form.getId()).getThumbnail());
        }
        populateForm(model, form);
        return "admin/product-form";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            productService.delete(id);
            ra.addFlashAttribute("success", "Đã xóa sản phẩm");
        } catch (DataIntegrityViolationException e) {
            ra.addFlashAttribute("error", "Sản phẩm đã nằm trong đơn hàng/phiếu nhập nên không thể xóa. Hãy đặt tồn kho về 0.");
        }
        return "redirect:/admin/products";
    }

    private void populateForm(Model model, ProductForm form) {
        model.addAttribute("form", form);
        model.addAttribute("types", ProductType.values());
        model.addAttribute("categoryRows", categoryService.flatTree());
        model.addAttribute("attributes", attributeService.findAll());
        model.addAttribute("suggestions", attributeService.valueSuggestions());
    }
}
