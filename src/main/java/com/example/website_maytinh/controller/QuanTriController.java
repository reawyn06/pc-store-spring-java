package com.example.website_maytinh.controller;

import com.example.website_maytinh.dto.NguoiDungDto;
import com.example.website_maytinh.entity.Role;
import com.example.website_maytinh.entity.User;
import com.example.website_maytinh.exception.NghiepVuException;
import com.example.website_maytinh.service.RoleService;
import com.example.website_maytinh.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

// Trang quản trị: quản lý người dùng và quyền (chỉ ROLE_ADMIN vào được - cấu hình ở SecurityConfig)
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class QuanTriController {

    private final UserService userService;
    private final RoleService roleService;

    // ===================== NGƯỜI DÙNG =====================

    @GetMapping("/users")
    public String danhSachNguoiDung(@RequestParam(defaultValue = "") String keyword,
                                    @RequestParam(defaultValue = "0") int page,
                                    Model model) {
        Page<User> users = userService.timKiem(keyword, page);
        model.addAttribute("users", users);
        model.addAttribute("keyword", keyword);
        return "admin/users";
    }

    @GetMapping("/users/new")
    public String formThemNguoiDung(Model model) {
        model.addAttribute("nguoiDungForm", new NguoiDungDto());
        return hienThiFormNguoiDung(model, true);
    }

    @PostMapping("/users/new")
    public String themNguoiDung(@Valid @ModelAttribute("nguoiDungForm") NguoiDungDto form,
                                BindingResult result,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (result.hasErrors()) {
            return hienThiFormNguoiDung(model, true);
        }

        try {
            userService.themMoi(form);
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return hienThiFormNguoiDung(model, true);
        }

        redirectAttributes.addFlashAttribute("success", "Đã thêm người dùng " + form.getUsername());
        return "redirect:/admin/users";
    }

    @GetMapping("/users/{id}/edit")
    public String formSuaNguoiDung(@PathVariable Long id, Model model) {
        model.addAttribute("nguoiDungForm", userService.layForm(id));
        return hienThiFormNguoiDung(model, false);
    }

    @PostMapping("/users/{id}/edit")
    public String suaNguoiDung(@PathVariable Long id,
                               @Valid @ModelAttribute("nguoiDungForm") NguoiDungDto form,
                               BindingResult result,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        form.setId(id);
        if (result.hasErrors()) {
            return hienThiFormNguoiDung(model, false);
        }

        try {
            userService.capNhat(id, form);
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return hienThiFormNguoiDung(model, false);
        }

        redirectAttributes.addFlashAttribute("success", "Đã cập nhật người dùng " + form.getUsername());
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String khoaMoKhoa(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            userService.khoaMoKhoa(id, principal.getName());
            redirectAttributes.addFlashAttribute("success", "Đã cập nhật trạng thái tài khoản");
        } catch (NghiepVuException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/delete")
    public String xoaNguoiDung(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            userService.xoa(id, principal.getName());
            redirectAttributes.addFlashAttribute("success", "Đã xóa người dùng");
        } catch (NghiepVuException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    private String hienThiFormNguoiDung(Model model, boolean isNew) {
        model.addAttribute("isNew", isNew);
        model.addAttribute("allRoles", roleService.layTatCa());
        return "admin/user-form";
    }

    // ===================== ROLE =====================

    @GetMapping("/roles")
    public String danhSachRole(Model model) {
        model.addAttribute("roles", roleService.layTatCa());
        return "admin/roles";
    }

    @GetMapping("/roles/new")
    public String formThemRole(Model model) {
        return hienThiFormRole(model, null, "");
    }

    @PostMapping("/roles/new")
    public String themRole(@RequestParam String roleName, RedirectAttributes redirectAttributes, Model model) {
        try {
            roleService.them(roleName.trim());
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return hienThiFormRole(model, null, roleName);
        }

        redirectAttributes.addFlashAttribute("success", "Đã thêm quyền " + roleName.trim());
        return "redirect:/admin/roles";
    }

    @GetMapping("/roles/{id}/edit")
    public String formSuaRole(@PathVariable Integer id, Model model) {
        Role role = roleService.layTheoId(id);
        return hienThiFormRole(model, role.getId(), role.getRoleName());
    }

    @PostMapping("/roles/{id}/edit")
    public String suaRole(@PathVariable Integer id,
                          @RequestParam String roleName,
                          RedirectAttributes redirectAttributes,
                          Model model) {
        try {
            roleService.capNhat(id, roleName.trim());
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return hienThiFormRole(model, id, roleName);
        }

        redirectAttributes.addFlashAttribute("success", "Đã cập nhật quyền");
        return "redirect:/admin/roles";
    }

    @PostMapping("/roles/{id}/delete")
    public String xoaRole(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            roleService.xoa(id);
            redirectAttributes.addFlashAttribute("success", "Đã xóa quyền");
        } catch (NghiepVuException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/roles";
    }

    // roleId = null nghĩa là đang thêm mới
    private String hienThiFormRole(Model model, Integer roleId, String roleName) {
        model.addAttribute("roleId", roleId);
        model.addAttribute("roleName", roleName);
        return "admin/role-form";
    }
}
