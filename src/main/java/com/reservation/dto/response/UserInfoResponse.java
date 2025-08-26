package com.reservation.dto.response;

/**
 * 用户信息响应DTO
 */
public class UserInfoResponse {
    private Integer userId;
    private String name;

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    private String avatar;
    private String email;

    // 构造函数
    public UserInfoResponse() {}

    public UserInfoResponse(Integer userId, String name, String email, String avatar) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.avatar = avatar;
    }

    // Getter和Setter方法
    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
} 