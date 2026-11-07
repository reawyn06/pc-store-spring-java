package com.example.website_maytinh.service;

import com.example.website_maytinh.entity.Role;

import java.util.List;

public interface RoleService {
    List<Role> layTatCa();
    Role layTheoId(Integer id);
    void them(String roleName);
    void capNhat(Integer id, String roleName);
    void xoa(Integer id);
}
