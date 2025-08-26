package com.reservation.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reservation.entity.User;
import com.reservation.mapper.UserMapper;
import com.reservation.utils.JwtUtils;
import com.reservation.utils.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 管理员JWT拦截器
 * 拦截管理员相关接口，验证JWT token和管理员权限
 */
@Slf4j
@Component
public class JwtTokenAdminInterceptor implements HandlerInterceptor {

    @Autowired
    private UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        
        // 从请求头中获取JWT token
        String token = getTokenFromRequest(request);
        
        // 验证token是否存在
        if (!StringUtils.hasText(token)) {
            log.warn("管理员接口缺少JWT token: {}", request.getRequestURI());
            return handleUnauthorized(response, "请提供JWT token");
        }
        
        // 验证token有效性
        if (!JwtUtils.validateToken(token)) {
            log.warn("管理员接口JWT token无效: {}", request.getRequestURI());
            return handleUnauthorized(response, "JWT token无效或已过期");
        }
        
        // 从token中获取用户ID
        String userId = JwtUtils.getUserIdFromToken(token);
        
        // 查询用户信息
        User user = userMapper.findById(Integer.parseInt(userId));
        if (user == null) {
            log.warn("管理员接口用户不存在: {}", userId);
            return handleUnauthorized(response, "用户不存在");
        }
        
        // 验证管理员权限
        if (!"admin".equalsIgnoreCase(user.getRole())) {
            log.warn("非管理员用户尝试访问管理员接口: 用户ID={}, 角色={}", userId, user.getRole());
            return handleForbidden(response, "需要管理员权限");
        }
        
        // 将用户信息存储到请求属性中
        request.setAttribute("userId", userId);
        request.setAttribute("userEmail", user.getEmail());
        request.setAttribute("userRole", user.getRole());
        
        log.debug("管理员JWT认证成功，用户ID: {}, 请求路径: {}", userId, request.getRequestURI());
        return true;
    }
    
    /**
     * 从请求头中提取JWT token
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7); // 去掉"Bearer "前缀
        }
        
        return null;
    }
    
    /**
     * 处理未授权请求
     */
    private boolean handleUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        
        Result<Object> errorResult = Result.error(message, 401);
        ObjectMapper mapper = new ObjectMapper();
        response.getWriter().write(mapper.writeValueAsString(errorResult));
        
        return false;
    }
    
    /**
     * 处理权限不足
     */
    private boolean handleForbidden(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        
        Result<Object> errorResult = Result.error(message, 403);
        ObjectMapper mapper = new ObjectMapper();
        response.getWriter().write(mapper.writeValueAsString(errorResult));
        
        return false;
    }
} 