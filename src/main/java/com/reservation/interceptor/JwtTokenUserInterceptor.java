package com.reservation.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reservation.utils.BaseContext;
import com.reservation.utils.JwtUtils;
import com.reservation.utils.Result;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 用户JWT拦截器
 * 拦截用户相关接口，验证 Access Token 有效性
 *
 * 策略：只校验签名和过期时间，不查 Redis，保证极致性能。
 * 安全性依靠：Access Token 有效期短（30分钟）。
 */
@Slf4j
@Component
public class JwtTokenUserInterceptor implements HandlerInterceptor {


    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {

        // 1. 从请求头中获取 Token
        String token = getTokenFromRequest(request);

        // 2. 验证 Token 是否存在
        if (!StringUtils.hasText(token)) {
            log.warn("IP: {} 访问接口 {} 缺少JWT token", request.getRemoteAddr(), request.getRequestURI());
            return handleUnauthorized(response, "未登录，请提供 Token");
        }

        try {
            // 3. 解析 Token (同时验证了签名和过期时间)
            // 如果 Token 过期或被篡改，parseToken 会直接抛出异常
            Claims claims = JwtUtils.parseToken(token);

            // 4. 获取用户信息
            String userId = claims.get("userId", String.class);
            String email = claims.get("email", String.class); // 假设 Token 里存了 email

            // 5. 存入 ThreadLocal (BaseContext)
            // 注意：claims获取的是Object，转String再转Integer比较稳妥
            if (StringUtils.hasText(userId)) {
                BaseContext.setCurrentId(Integer.parseInt(userId));
            }

            // 6. (可选) 将解析出的信息放入 request 域，方便 Controller 直接取用 (如果不用 BaseContext)
            request.setAttribute("userId", userId);
            request.setAttribute("userEmail", email);

            // log.debug("认证成功 ID: {}", userId); // 生产环境建议关闭 debug
            return true;

        } catch (Exception e) {
            // 捕获所有 JWT 相关异常 (ExpiredJwtException, SignatureException 等)
            log.warn("Token 校验失败: {} | 路径: {}", e.getMessage(), request.getRequestURI());
            // 统一返回 401，前端收到 401 后应该尝试调用 /refresh 接口
            return handleUnauthorized(response, "Token 无效或已过期");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        // 必须清理 ThreadLocal，防止内存泄漏和线程复用导致的数据污染
        BaseContext.removeCurrentId();
    }

    /**
     * 从请求头中提取 Bearer Token
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        // 标准格式为 "Bearer <token>"
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        // 兼容不带 Bearer 的情况 (可选)
        return bearerToken;
    }

    /**
     * 返回 401 未授权响应
     */
    private boolean handleUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 设置 HTTP 状态码 401
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");

        // 使用统一的 Result 结构
        Result<Object> errorResult = Result.error(message, 401);

        // 手动序列化为 JSON
        ObjectMapper mapper = new ObjectMapper();
        response.getWriter().write(mapper.writeValueAsString(errorResult));

        return false;
    }
}