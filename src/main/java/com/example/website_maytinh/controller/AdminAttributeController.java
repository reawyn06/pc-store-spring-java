package com.example.website_maytinh.controller;

import com.example.website_maytinh.service.AttributeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/attributes")
public class AdminAttributeController {

    private final AttributeService attributeService;

    public AdminAttributeController(AttributeService attributeService) {
        this.attributeService = attributeService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("attributes", attributeService.findAll());
        model.addAttribute("usage", attributeService.usageCounts());
        return "admin/attribute-list";
    }

    @PostMapping("/save")
    public String save(@RequestParam(required = false) Integer id, @RequestParam String name, Model model, RedirectAttributes ra) {
        try {
            attributeService.save(id, name);
            ra.addFlashAttribute("success", "Đã lưu thuộc tính");
        } catch (IllegalArgumentException e) {
            model.addAttribute("attributes", attributeService.findAll());
            model.addAttribute("usage", attributeService.usageCounts());
            model.addAttribute("failedId", id);
            model.addAttribute("attemptedName", name);
            model.addAttribute("formError", e.getMessage());
            return "admin/attribute-list";
        }
        return "redirect:/admin/attributes";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, RedirectAttributes ra) {
        try {
            attributeService.delete(id);
            ra.addFlashAttribute("success", "Đã xóa thuộc tính");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/attributes";
    }
}
