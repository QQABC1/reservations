package com.reservation.service.impl;

import com.reservation.dto.request.LoginRequest;
import com.reservation.dto.request.RegisterRequest;
import com.reservation.dto.response.UserInfoResponse;
import com.reservation.entity.User;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.UserMapper;
import com.reservation.service.UserService;
import com.reservation.utils.JwtUtils;
import com.reservation.utils.PasswordUtils;
import com.reservation.utils.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.relational.core.sql.In;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户服务实现类
 */
@Slf4j
@Service
public class UserServiceImpl implements UserService {
    
    @Autowired
    private UserMapper userMapper;
    
    @Override
    public Result<UserInfoResponse> register(RegisterRequest request) {
        // 参数验证
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new BusinessException("姓名不能为空");
        }
        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new BusinessException("邮箱不能为空");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new BusinessException("密码长度不能少于6位");
        }
        
        // 检查邮箱是否已存在
        if (userMapper.existsByEmail(request.getEmail())) {
            throw new BusinessException("该邮箱地址已被注册");
        }
        
        // 创建新用户
        User user = new User(
                request.getEmail(),
                PasswordUtils.encryptPassword(request.getPassword()),
                request.getName()
        );
        
        // 保存用户
        userMapper.insert(user);
        
        // 返回用户信息
        UserInfoResponse userInfo = new UserInfoResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAvatar()
        );
        
        return Result.success("用户注册成功", userInfo);
    }
    
    @Override
    public Result<Object> login(LoginRequest request) {
        // 参数验证
        if (request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new BusinessException("邮箱不能为空");
        }
        if (request.getPassword() == null || request.getPassword().isEmpty()) {
            throw new BusinessException("密码不能为空");
        }
        
        // 根据邮箱查询用户
        User user = userMapper.findByEmail(request.getEmail());
        if (user == null) {
            throw new BusinessException("邮箱或密码不正确");
        }
        
        // 验证密码
        if (!PasswordUtils.verifyPassword(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("邮箱或密码不正确");
        }
        
        // 生成JWT Token
        String token = JwtUtils.generateToken(user.getId().toString(), user.getEmail());
        
        // 构建用户信息
        UserInfoResponse userInfo = new UserInfoResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAvatar()
        );
        
        // 构建返回数据
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("user", userInfo);
        return Result.success("登录成功", data);
    }
    
    @Override
    public UserInfoResponse getUserInfo(String userId) {
        User user = userMapper.findById(Integer.parseInt(userId));
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        return new UserInfoResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAvatar()
        );
    }


    @Override
    public Result<Object> updateUserInfo(User user, HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        if(userId == null){
            throw new BusinessException("用户不存在");
        }
        user.setId(userId);
        userMapper.update(user);
        return Result.success("用户信息更新成功");
    }
}
