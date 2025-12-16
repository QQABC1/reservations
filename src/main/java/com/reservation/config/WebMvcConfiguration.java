package com.reservation.config;

import com.reservation.interceptor.JwtTokenAdminInterceptor;
import com.reservation.interceptor.JwtTokenUserInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurationSupport;

/**
 * Web MVC配置类
 * 注册自定义拦截器
 */
@Slf4j
@Configuration
public class WebMvcConfiguration extends WebMvcConfigurationSupport {

    @Autowired
    private JwtTokenAdminInterceptor jwtTokenAdminInterceptor;

    @Autowired
    private JwtTokenUserInterceptor jwtTokenUserInterceptor;

    /**
     * 注册自定义拦截器
     *
     * @param registry
     */
    @Override
    protected void addInterceptors(InterceptorRegistry registry) {
        log.info("开始注册自定义拦截器...");
        
//        // 注册管理员拦截器
//        registry.addInterceptor(jwtTokenAdminInterceptor)
//                .addPathPatterns("/api/admin/**")
//                .excludePathPatterns("/api/admin/login");

        // 注册用户拦截器
        registry.addInterceptor(jwtTokenUserInterceptor)
                .addPathPatterns("/api/hotels/**", "/api/orders/**",  "/api/auth/user/**", "/api/seckill/**", "/api/reviews/**", "/api/auth/coupons","/api/chat/**", "api/admin/**")
                .excludePathPatterns("/api/auth/user/login", "/api/auth/user/register");


        log.info("自定义拦截器注册完成");
    }
} 