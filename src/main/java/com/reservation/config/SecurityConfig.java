package com.reservation.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 安全配置类：密码加密等
 */
@Configuration
public class SecurityConfig {

    // 密码加密器：用于加密存储用户密码
    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt加密算法：自动加盐，安全性高
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 关闭CSRF（前后端分离项目通常关闭）
                .csrf(csrf -> csrf.disable())
                // 允许所有请求通过，由自定义拦截器处理认证
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().permitAll()
                );

        return http.build();
    }
}
    