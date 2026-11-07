package com.example.website_maytinh.controller;

import com.example.website_maytinh.entity.Category;
import com.example.website_maytinh.service.CategoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/categories")
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** Một trang vừa liệt kê cây danh mục vừa có form thêm/sửa (editId != null => đang sửa). */
    @GetMapping
    public String list(@RequestParam(required = false) Integer editId, Model model) {
        model.addAttribute("rows", categoryService.flatTree());
        if (editId != null) {
            Category c = categoryService.get(editId);
            model.addAttribute("editing", c);
            model.addAttribute("editParentId", c.getParent() == null ? null : c.getParent().getId());
        }
        return "admin/category-list";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Integer id, @RequestParam String name,
                       @RequestParam(required = false) Integer parentId, Model model, RedirectAttributes ra) {
        try {
            categoryService.save(id, name, parentId);
            ra.addFlashAttribute("success", "Đã lưu danh mục");
        } catch (IllegalArgumentException e) {
            Category attempted = new Category();
            attempted.setId(id);
            attempted.setName(name);
            model.addAttribute("rows", categoryService.flatTree());
            model.addAttribute("editing", attempted);
            model.addAttribute("editParentId", parentId);
            model.addAttribute("formError", e.getMessage());
            return "admin/category-list";
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, RedirectAttributes ra) {
        try {
            categoryService.delete(id);
            ra.addFlashAttribute("success", "Đã xóa danh mục");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/categories";
    }
}
