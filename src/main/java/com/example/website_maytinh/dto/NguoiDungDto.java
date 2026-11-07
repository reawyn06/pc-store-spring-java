package com.example.website_maytinh.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class NguoiDungDto {

    private Long id;

    @NotBlank(message = "Vui lòng nhập tên đăng nhập")
    @Size(min = 4, max = 50, message = "Tên đăng nhập từ 4 đến 50 ký tự")
    @Pattern(regexp = "^[a-zA-Z0-9_]*$", message = "Tên đăng nhập chỉ gồm chữ, số và dấu gạch dưới")
    private String username;

    // Thêm mới: bắt buộc. Sửa: để trống nếu không đổi mật khẩu
    private String matKhau;

    @NotBlank(message = "Vui lòng nhập họ và tên")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String hoTen;

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không hợp lệ")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @Pattern(regexp = "^(0[0-9]{9})?$", message = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0")
    private String soDienThoai;

    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String diaChi;

    private Boolean hoatDong = true;

    private List<Integer> roleIds = new ArrayList<>();
}
