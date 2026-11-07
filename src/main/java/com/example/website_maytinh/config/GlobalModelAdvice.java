package com.example.website_maytinh.config;

import com.example.website_maytinh.entity.Category;
import com.example.website_maytinh.service.CategoryService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.util.List;

/** Cung cấp danh mục gốc cho menu header ở mọi trang. */
@ControllerAdvice
public class GlobalModelAdvice {

    private final CategoryService categoryService;

    public GlobalModelAdvice(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @ModelAttribute("navCategories")
    public List<Category> navCategories(jakarta.servlet.http.HttpServletRequest request) {
        // Error rendering must not depend on the database that may have failed.
        if (request.getDispatcherType() == jakarta.servlet.DispatcherType.ERROR
                || request.getRequestURI().equals(request.getContextPath() + "/error")) return List.of();
        return categoryService.findRoots();
    }
}
