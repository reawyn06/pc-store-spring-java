package com.example.website_maytinh.service;

import com.example.website_maytinh.dto.DangKyDto;
import com.example.website_maytinh.dto.HoSoDto;
import com.example.website_maytinh.dto.MatKhauDto;
import com.example.website_maytinh.dto.NguoiDungDto;
import com.example.website_maytinh.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {

    // Khách hàng
    void dangKy(DangKyDto dto);
    HoSoDto layHoSo(String username);
    void capNhatHoSo(String username, HoSoDto dto);
    void doiMatKhau(String username, MatKhauDto dto);

    // Quên mật khẩu
    void guiLinkDatLaiMatKhau(String email);
    boolean kiemTraToken(String token);
    void datLaiMatKhau(MatKhauDto dto);

    // Admin
    Page<User> timKiem(String keyword, int trang);
    NguoiDungDto layForm(Long id);
    void themMoi(NguoiDungDto dto);
    void capNhat(Long id, NguoiDungDto dto);
    void khoaMoKhoa(Long id, String usernameDangNhap);
    void xoa(Long id, String usernameDangNhap);
}
