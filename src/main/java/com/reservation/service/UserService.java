package com.reservation.service;

import com.reservation.dto.request.LoginRequest;
import com.reservation.dto.request.RegisterRequest;
import com.reservation.dto.response.UserInfoResponse;
import com.reservation.entity.User;
import com.reservation.utils.Result;

import javax.servlet.http.HttpServletRequest;


public interface UserService {
    
    /**
     * 用户注册
     * @param request 注册请求
     * @return 注册结果
     */
    Result<UserInfoResponse> register(RegisterRequest request);
    
    /**
     * 用户登录
     * @param request 登录请求
     * @return 登录结果
     */
    Result<Object> login(LoginRequest request);
    
    /**
     * 根据用户ID获取用户信息
     * @param userId 用户ID
     * @return 用户信息
     */
    UserInfoResponse getUserInfo(String userId);

    /**
     * 更新用户信息
     * @return
     */
    Result<Object> updateUserInfo(User user, HttpServletRequest request);
}
