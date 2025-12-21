package com.reservation.controller;

import com.reservation.dto.request.LoginRequest;
import com.reservation.dto.request.RegisterRequest;
import com.reservation.dto.request.UserCouponListRequest;
import com.reservation.dto.response.UserInfoResponse;
import com.reservation.entity.User;
import com.reservation.service.UserService;
import com.reservation.utils.Result;
import com.reservation.vo.UserCouponListVO;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 用户控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
public class UserController {
    
    @Autowired
    private UserService userService;
    
    /**
     * 用户注册
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<Result<UserInfoResponse>> register(@RequestBody RegisterRequest request) {
        Result<UserInfoResponse> result = userService.register(request);
        return ResponseEntity.status(200).body(result);
    }
    
    /**
     * 用户登录
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<Result<Object>> login(@RequestBody LoginRequest request) {
        Result<Object> result = userService.login(request);
        return ResponseEntity.status(200).body(result);
    }
    
    /**
     * 获取用户信息
     * GET /api/auth/user/{userId}
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Result<UserInfoResponse>> getUserInfo(@PathVariable String userId) {
        UserInfoResponse userInfo = userService.getUserInfo(userId);
        Result<UserInfoResponse> result = Result.success("获取用户信息成功", userInfo);
        return ResponseEntity.status(200).body(result);
    }

    @PutMapping("/user/profile")
    public ResponseEntity<Result<Object>> updateUserInfo(@RequestBody User user, HttpServletRequest request) {
        Result<Object> result = userService.updateUserInfo(user,request);
        return ResponseEntity.status(200).body(result);
    }

    /**
     * 获取当前用户的优惠券列表
     * @param request 包含分页和状态筛选参数
     * @return 用户的优惠券列表
     */
    @GetMapping("/coupons")
    public Result<UserCouponListVO> getUserCoupons(UserCouponListRequest request) {
        UserCouponListVO data = userService.getUserCoupons(request);
        return Result.success("查询成功", data);
    }

    /**
     * 刷新 Token 接口
     * 前端在 401 时静默调用此接口
     */
    @PostMapping("/refresh")
    public Result<Object> refreshToken(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        return userService.refreshToken(refreshToken);
    }

    /**
     * 退出登录接口
     */
    @PostMapping("/logout")
    public Result<Object> logout() {
        return userService.logout();
    }
}
