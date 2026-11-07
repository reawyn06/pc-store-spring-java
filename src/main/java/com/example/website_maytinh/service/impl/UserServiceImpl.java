package com.example.website_maytinh.service.impl;

import com.example.website_maytinh.dto.DangKyDto;
import com.example.website_maytinh.dto.HoSoDto;
import com.example.website_maytinh.dto.MatKhauDto;
import com.example.website_maytinh.dto.NguoiDungDto;
import com.example.website_maytinh.entity.Role;
import com.example.website_maytinh.entity.User;
import com.example.website_maytinh.exception.KhongTimThayException;
import com.example.website_maytinh.exception.NghiepVuException;
import com.example.website_maytinh.repository.RoleRepository;
import com.example.website_maytinh.repository.UserRepository;
import com.example.website_maytinh.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final int PAGE_SIZE = 10;
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int TOKEN_EXPIRE_MINUTES = 15;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;

    @Value("${app.base-url}")
    private String baseUrl;

    // ===================== ĐĂNG NHẬP =====================

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + username));

        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getRoleName()))
                .collect(Collectors.toList());

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .disabled(!Boolean.TRUE.equals(user.getIsActive()))
                .build();
    }

    // ===================== KHÁCH HÀNG =====================

    @Override
    public void dangKy(DangKyDto dto) {
        if (!dto.getMatKhau().equals(dto.getXacNhanMatKhau())) {
            throw new NghiepVuException("Mật khẩu xác nhận không khớp");
        }
        kiemTraTrungTaiKhoan(dto.getUsername().trim(), dto.getEmail().trim());

        Role userRole = roleRepository.findByRoleName(Role.ROLE_USER)
                .orElseThrow(() -> new NghiepVuException("Hệ thống chưa có quyền ROLE_USER"));

        User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setPassword(passwordEncoder.encode(dto.getMatKhau()));
        user.setFullName(dto.getHoTen().trim());
        user.setEmail(dto.getEmail().trim());
        user.setPhone(dto.getSoDienThoai());
        user.setIsActive(true);
        user.getRoles().add(userRole);
        userRepository.save(user);
    }

    @Override
    public HoSoDto layHoSo(String username) {
        User user = timTheoUsername(username);
        HoSoDto dto = new HoSoDto();
        dto.setHoTen(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setSoDienThoai(user.getPhone());
        dto.setDiaChi(user.getAddress());
        return dto;
    }

    @Override
    public void capNhatHoSo(String username, HoSoDto dto) {
        User user = timTheoUsername(username);
        String email = dto.getEmail().trim();

        if (userRepository.existsByEmailAndIdNot(email, user.getId())) {
            throw new NghiepVuException("Email đã được sử dụng bởi tài khoản khác");
        }

        user.setFullName(dto.getHoTen().trim());
        user.setEmail(email);
        user.setPhone(dto.getSoDienThoai());
        user.setAddress(dto.getDiaChi());
        userRepository.save(user);
    }

    @Override
    public void doiMatKhau(String username, MatKhauDto dto) {
        User user = timTheoUsername(username);

        if (dto.getMatKhauCu() == null || !passwordEncoder.matches(dto.getMatKhauCu(), user.getPassword())) {
            throw new NghiepVuException("Mật khẩu hiện tại không đúng");
        }
        if (!dto.getMatKhauMoi().equals(dto.getXacNhanMatKhau())) {
            throw new NghiepVuException("Mật khẩu xác nhận không khớp");
        }

        user.setPassword(passwordEncoder.encode(dto.getMatKhauMoi()));
        userRepository.save(user);
    }

    // ===================== QUÊN MẬT KHẨU =====================

    @Override
    public void guiLinkDatLaiMatKhau(String email) {
        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            return;
        }

        user.setResetToken(UUID.randomUUID().toString());
        user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(TOKEN_EXPIRE_MINUTES));
        userRepository.save(user);

        String link = baseUrl + "/reset-password?token=" + user.getResetToken();
        guiMail(user, link);
    }

    @Override
    public boolean kiemTraToken(String token) {
        return timTheoToken(token).isPresent();
    }

    @Override
    public void datLaiMatKhau(MatKhauDto dto) {
        if (!dto.getMatKhauMoi().equals(dto.getXacNhanMatKhau())) {
            throw new NghiepVuException("Mật khẩu xác nhận không khớp");
        }

        User user = timTheoToken(dto.getToken())
                .orElseThrow(() -> new NghiepVuException("Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn"));

        user.setPassword(passwordEncoder.encode(dto.getMatKhauMoi()));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);
    }

    // ===================== ADMIN =====================

    @Override
    public Page<User> timKiem(String keyword, int trang) {
        Pageable pageable = PageRequest.of(Math.max(trang, 0), PAGE_SIZE, Sort.by("id").descending());
        String key = keyword == null ? "" : keyword.trim();
        return userRepository.timKiem(key, pageable);
    }

    @Override
    public NguoiDungDto layForm(Long id) {
        User user = timTheoId(id);
        NguoiDungDto dto = new NguoiDungDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setHoTen(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setSoDienThoai(user.getPhone());
        dto.setDiaChi(user.getAddress());
        dto.setHoatDong(user.getIsActive());
        dto.setRoleIds(user.getRoles().stream().map(Role::getId).collect(Collectors.toList()));
        return dto;
    }

    @Override
    public void themMoi(NguoiDungDto dto) {
        kiemTraDoDaiMatKhau(dto.getMatKhau());
        kiemTraTrungTaiKhoan(dto.getUsername().trim(), dto.getEmail().trim());

        User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setPassword(passwordEncoder.encode(dto.getMatKhau()));
        ganThongTin(user, dto);
        userRepository.save(user);
    }

    @Override
    public void capNhat(Long id, NguoiDungDto dto) {
        User user = timTheoId(id);

        if (userRepository.existsByEmailAndIdNot(dto.getEmail().trim(), id)) {
            throw new NghiepVuException("Email đã được sử dụng bởi tài khoản khác");
        }

        if (dto.getMatKhau() != null && !dto.getMatKhau().isBlank()) {
            kiemTraDoDaiMatKhau(dto.getMatKhau());
            user.setPassword(passwordEncoder.encode(dto.getMatKhau()));
        }
        ganThongTin(user, dto);
        userRepository.save(user);
    }

    @Override
    public void khoaMoKhoa(Long id, String usernameDangNhap) {
        User user = timTheoId(id);
        if (user.getUsername().equals(usernameDangNhap)) {
            throw new NghiepVuException("Không thể khóa chính tài khoản đang đăng nhập");
        }

        user.setIsActive(!Boolean.TRUE.equals(user.getIsActive()));
        userRepository.save(user);
    }

    @Override
    public void xoa(Long id, String usernameDangNhap) {
        User user = timTheoId(id);
        if (user.getUsername().equals(usernameDangNhap)) {
            throw new NghiepVuException("Không thể xóa chính tài khoản đang đăng nhập");
        }

        try {
            userRepository.delete(user);
        } catch (DataIntegrityViolationException e) {
            // Vd: tài khoản đã lập phiếu nhập hàng nên bị ràng buộc khóa ngoại
            throw new NghiepVuException("Tài khoản đã có dữ liệu liên quan, hãy khóa tài khoản thay vì xóa");
        }
    }

    // ===================== HÀM DÙNG CHUNG =====================

    private User timTheoId(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy người dùng có id = " + id));
    }

    private User timTheoUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy tài khoản: " + username));
    }


    private Optional<User> timTheoToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByResetToken(token)
                .filter(user -> user.getResetTokenExpiry() != null
                        && user.getResetTokenExpiry().isAfter(LocalDateTime.now()));
    }

    private void kiemTraTrungTaiKhoan(String username, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new NghiepVuException("Tên đăng nhập đã tồn tại");
        }
        if (userRepository.existsByEmail(email)) {
            throw new NghiepVuException("Email đã được sử dụng");
        }
    }

    private void kiemTraDoDaiMatKhau(String matKhau) {
        if (matKhau == null || matKhau.length() < MIN_PASSWORD_LENGTH) {
            throw new NghiepVuException("Mật khẩu phải từ " + MIN_PASSWORD_LENGTH + " ký tự trở lên");
        }
    }

    private void ganThongTin(User user, NguoiDungDto dto) {
        if (dto.getRoleIds() == null || dto.getRoleIds().isEmpty()) {
            throw new NghiepVuException("Vui lòng chọn ít nhất một quyền");
        }

        user.setFullName(dto.getHoTen().trim());
        user.setEmail(dto.getEmail().trim());
        user.setPhone(dto.getSoDienThoai());
        user.setAddress(dto.getDiaChi());
        user.setIsActive(Boolean.TRUE.equals(dto.getHoatDong()));
        user.setRoles(new HashSet<>(roleRepository.findAllById(dto.getRoleIds())));
    }

    private void guiMail(User user, String link) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(user.getEmail());
        message.setSubject("PC STORE - Đặt lại mật khẩu");
        message.setText("Xin chào " + user.getFullName() + ",\n\n"
                + "Bạn vừa yêu cầu đặt lại mật khẩu. Nhấn vào liên kết bên dưới (có hiệu lực "
                + TOKEN_EXPIRE_MINUTES + " phút):\n" + link + "\n\n"
                + "Nếu bạn không yêu cầu, hãy bỏ qua email này.");

        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.error("Gửi mail đặt lại mật khẩu thất bại: {}", e.getMessage());
            throw new NghiepVuException("Không gửi được email, vui lòng thử lại sau");
        }
    }
}
