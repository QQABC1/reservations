package com.reservation.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT工具类
 */
public class JwtUtils {

    // 秘钥 (生产环境建议放在配置文件中)
    private static final String SECRET = "yo1u1r1verysecureandlongsecretkey123456kkkkk";
    // Access Token 有效期：30分钟
    public static final long ACCESS_TOKEN_EXPIRATION = 30 * 60 * 1000;

    // Refresh Token 有效期：7天
    public static final long REFRESH_TOKEN_EXPIRATION = 7 * 24 * 60 * 60 * 1000;

    /**
     * 生成 Token 的通用方法
     * @param userId 用户ID
     * @param email 用户邮箱
     * @param expirationTime 过期时间(毫秒)
     * @return Token字符串
     */
    public static String generateToken(String userId, String email, long expirationTime) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("email", email);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(userId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(SignatureAlgorithm.HS256, SECRET)
                .compact();
    }

    // 生成 Access Token
    public static String generateAccessToken(String userId, String email) {
        return generateToken(userId, email, ACCESS_TOKEN_EXPIRATION);
    }

    // 生成 Refresh Token
    public static String generateRefreshToken(String userId, String email) {
        return generateToken(userId, email, REFRESH_TOKEN_EXPIRATION);
    }

    /**
     * 解析 Token（目标代码新增核心方法）
     * @param token JWT Token字符串
     * @return 解析后的Claims对象
     */
    public static Claims parseToken(String token) {
        return Jwts.parser()
                .setSigningKey(SECRET)
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 验证JWT Token（保留原命名，复用parseToken简化逻辑）
     * @param token JWT Token字符串
     * @return 是否有效
     */
    public static boolean validateToken(String token) {
        try {
            // 解析成功则表示Token有效（签名正确、未过期等）
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从Token中获取用户ID（保留原命名，复用parseToken简化逻辑）
     * @param token JWT Token字符串
     * @return 用户ID
     */
    public static String getUserIdFromToken(String token) {
        return parseToken(token).get("userId", String.class);
    }

    /**
     * 从Token中获取用户邮箱（保留原命名，复用parseToken简化逻辑）
     * @param token JWT Token字符串
     * @return 用户邮箱
     */
    public static String getEmailFromToken(String token) {
        return parseToken(token).get("email", String.class);
    }

    /**
     * 检查Token是否过期（保留原命名，适配目标代码的parseToken实现）
     * @param token JWT Token字符串
     * @return 是否过期
     */
    public static boolean isTokenExpired(String token) {
        try {
            return parseToken(token).getExpiration().before(new Date());
        } catch (Exception e) {
            return true;
        }
    }
}