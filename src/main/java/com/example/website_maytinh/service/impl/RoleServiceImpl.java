package com.example.website_maytinh.service.impl;

import com.example.website_maytinh.entity.Role;
import com.example.website_maytinh.exception.KhongTimThayException;
import com.example.website_maytinh.exception.NghiepVuException;
import com.example.website_maytinh.repository.RoleRepository;
import com.example.website_maytinh.repository.UserRepository;
import com.example.website_maytinh.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;

    @Override
    public List<Role> layTatCa() {
        return roleRepository.findAll();
    }

    @Override
    public Role layTheoId(Integer id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new KhongTimThayException("Không tìm thấy quyền có id = " + id));
    }

    @Override
    public void them(String roleName) {
        kiemTraTenRole(roleName);
        if (roleRepository.findByRoleName(roleName).isPresent()) {
            throw new NghiepVuException("Quyền này đã tồn tại");
        }

        Role role = new Role();
        role.setRoleName(roleName);
        roleRepository.save(role);
    }

    @Override
    public void capNhat(Integer id, String roleName) {
        Role role = layTheoId(id);
        kiemTraRoleMacDinh(role);
        kiemTraTenRole(roleName);

        boolean trungVoiRoleKhac = roleRepository.findByRoleName(roleName)
                .filter(other -> !other.getId().equals(id))
                .isPresent();
        if (trungVoiRoleKhac) {
            throw new NghiepVuException("Quyền này đã tồn tại");
        }

        role.setRoleName(roleName);
        roleRepository.save(role);
    }

    @Override
    public void xoa(Integer id) {
        Role role = layTheoId(id);
        kiemTraRoleMacDinh(role);

        if (userRepository.existsByRolesId(id)) {
            throw new NghiepVuException("Quyền đang được gán cho người dùng, không thể xóa");
        }
        roleRepository.delete(role);
    }

    private void kiemTraTenRole(String roleName) {
        if (roleName == null || !roleName.matches("^ROLE_[A-Z0-9_]+$")) {
            throw new NghiepVuException("Tên quyền phải viết hoa và bắt đầu bằng ROLE_ (ví dụ: ROLE_STAFF)");
        }
    }


    private void kiemTraRoleMacDinh(Role role) {
        String ten = role.getRoleName();
        if (Role.ROLE_ADMIN.equals(ten) || Role.ROLE_USER.equals(ten)) {
            throw new NghiepVuException("Không thể sửa hoặc xóa quyền mặc định của hệ thống");
        }
    }
}
