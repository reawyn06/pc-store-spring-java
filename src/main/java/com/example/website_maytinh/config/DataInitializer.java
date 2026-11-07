package com.example.website_maytinh.config;

import com.example.website_maytinh.entity.Role;
import com.example.website_maytinh.entity.User;
import com.example.website_maytinh.repository.RoleRepository;
import com.example.website_maytinh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Role adminRole = createRoleIfNotExists(Role.ROLE_ADMIN);
        createRoleIfNotExists(Role.ROLE_USER);

        String initialPassword = System.getenv("STORE_ADMIN_PASSWORD");
        if (initialPassword != null && !initialPassword.isBlank() && !userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode(initialPassword));
            admin.setFullName("Quản trị viên");
            admin.setEmail("admin@pcstore.com");
            admin.setIsActive(true);
            admin.getRoles().add(adminRole);
            userRepository.save(admin);
        }
    }

    private Role createRoleIfNotExists(String roleName) {
        return roleRepository.findByRoleName(roleName).orElseGet(() -> {
            Role role = new Role();
            role.setRoleName(roleName);
            return roleRepository.save(role);
        });
    }
}
