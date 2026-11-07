package com.example.website_maytinh.controller;

import com.example.website_maytinh.dto.DangKyDto;
import com.example.website_maytinh.dto.HoSoDto;
import com.example.website_maytinh.dto.MatKhauDto;
import com.example.website_maytinh.exception.NghiepVuException;
import com.example.website_maytinh.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

// Các trang của khách hàng: đăng nhập, đăng ký, quên mật khẩu, hồ sơ cá nhân
@Controller
@RequiredArgsConstructor
public class TaiKhoanController {

    private final UserService userService;

    // ---------- Đăng nhập (việc xử lý đăng nhập do Spring Security làm) ----------

    @GetMapping("/login")
    public String trangDangNhap() {
        return "web/login";
    }

    // ---------- Đăng ký ----------

    @GetMapping("/register")
    public String trangDangKy(Model model) {
        model.addAttribute("dangKyDto", new DangKyDto());
        return "web/register";
    }

    @PostMapping("/register")
    public String dangKy(@Valid @ModelAttribute("dangKyDto") DangKyDto dto,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            return "web/register";
        }

        try {
            userService.dangKy(dto);
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return "web/register";
        }

        redirectAttributes.addFlashAttribute("success", "Đăng ký thành công, vui lòng đăng nhập");
        return "redirect:/login";
    }

    // ---------- Quên mật khẩu ----------

    @GetMapping("/forgot-password")
    public String trangQuenMatKhau() {
        return "web/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String guiLinkQuenMatKhau(@RequestParam String email, Model model) {
        try {
            userService.guiLinkDatLaiMatKhau(email.trim());
            model.addAttribute("success", "Nếu email tồn tại trong hệ thống, liên kết đặt lại mật khẩu đã được gửi đến email của bạn.");
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "web/forgot-password";
    }

    @GetMapping("/reset-password")
    public String trangDatLaiMatKhau(@RequestParam String token, Model model) {
        MatKhauDto dto = new MatKhauDto();
        dto.setToken(token);
        model.addAttribute("matKhauDto", dto);
        model.addAttribute("tokenValid", userService.kiemTraToken(token));
        return "web/reset-password";
    }

    @PostMapping("/reset-password")
    public String datLaiMatKhau(@Valid @ModelAttribute("matKhauDto") MatKhauDto dto,
                                BindingResult result,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        model.addAttribute("tokenValid", true);
        if (result.hasErrors()) {
            return "web/reset-password";
        }

        try {
            userService.datLaiMatKhau(dto);
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return "web/reset-password";
        }

        redirectAttributes.addFlashAttribute("success", "Đặt lại mật khẩu thành công, vui lòng đăng nhập");
        return "redirect:/login";
    }

    // ---------- Hồ sơ cá nhân ----------

    @GetMapping("/profile")
    public String trangHoSo(Principal principal, Model model) {
        model.addAttribute("hoSoDto", userService.layHoSo(principal.getName()));
        model.addAttribute("matKhauDto", new MatKhauDto());
        return "web/profile";
    }

    @PostMapping("/profile")
    public String capNhatHoSo(@Valid @ModelAttribute("hoSoDto") HoSoDto dto,
                              BindingResult result,
                              Principal principal,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        model.addAttribute("matKhauDto", new MatKhauDto());
        if (result.hasErrors()) {
            return "web/profile";
        }

        try {
            userService.capNhatHoSo(principal.getName(), dto);
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return "web/profile";
        }

        redirectAttributes.addFlashAttribute("success", "Cập nhật thông tin thành công");
        return "redirect:/profile";
    }

    @PostMapping("/profile/change-password")
    public String doiMatKhau(@Valid @ModelAttribute("matKhauDto") MatKhauDto dto,
                             BindingResult result,
                             Principal principal,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        model.addAttribute("hoSoDto", userService.layHoSo(principal.getName()));
        if (result.hasErrors()) {
            return "web/profile";
        }

        try {
            userService.doiMatKhau(principal.getName(), dto);
        } catch (NghiepVuException e) {
            model.addAttribute("error", e.getMessage());
            return "web/profile";
        }

        redirectAttributes.addFlashAttribute("success", "Đổi mật khẩu thành công");
        return "redirect:/profile";
    }
}
