package com.example.website_maytinh.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers("/error", "/error/**").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/profile/**", "/orders/**", "/checkout/**").authenticated()
                        // Còn lại cho phép tất cả (khách vãng lai vẫn xem hàng, build PC, mua hàng được)
                        .anyRequest().permitAll()
                )
                .exceptionHandling(errors -> errors.accessDeniedHandler((request, response, denied) ->
                        response.sendError(403)))
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/", false)
                        .failureHandler(loginFailureHandler())
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }

    // Phân biệt tài khoản bị khóa với sai tên đăng nhập / mật khẩu
    private AuthenticationFailureHandler loginFailureHandler() {
        return (request, response, exception) -> {
            String url = request.getContextPath() + "/login?error";
            if (exception instanceof DisabledException) {
                url = request.getContextPath() + "/login?locked";
            }
            response.sendRedirect(url);
        };
    }
}
