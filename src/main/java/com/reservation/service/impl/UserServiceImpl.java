package com.reservation.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.reservation.dto.UserCouponInfo;
import com.reservation.dto.request.LoginRequest;
import com.reservation.dto.request.RegisterRequest;
import com.reservation.dto.request.UserCouponListRequest;
import com.reservation.dto.response.UserInfoResponse;
import com.reservation.entity.User;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.UserCouponMapper;
import com.reservation.mapper.UserMapper;
import com.reservation.service.UserService;
import com.reservation.utils.BaseContext;
import com.reservation.utils.JwtUtils;
import com.reservation.utils.PasswordUtils;
import com.reservation.utils.Result;
import com.reservation.vo.PaginationVO;
import com.reservation.vo.UserCouponListVO;
import com.reservation.vo.UserCouponVO;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.relational.core.sql.In;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 用户服务实现类
 */
@Slf4j
@Service
public class UserServiceImpl implements UserService {
    
    @Autowired
    private UserMapper userMapper;



    @Autowired
    private UserCouponMapper userCouponMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    // Redis Key 前缀
    private static final String LOGIN_TOKEN_KEY_PREFIX = "login:token:";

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

        String userIdStr = user.getId().toString();

        // 1. 生成双 Token
        String accessToken = JwtUtils.generateAccessToken(userIdStr, user.getEmail());
        String refreshToken = JwtUtils.generateRefreshToken(userIdStr, user.getEmail());

        // 2. 将 Refresh Token 存入 Redis，绑定用户ID
        // Key: login:token:{userId}  Value: refreshToken  TTL: 7天
        String redisKey = LOGIN_TOKEN_KEY_PREFIX + userIdStr;
        redisTemplate.opsForValue().set(redisKey, refreshToken, JwtUtils.REFRESH_TOKEN_EXPIRATION, TimeUnit.MILLISECONDS);
        
        // 构建用户信息
        UserInfoResponse userInfo = new UserInfoResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAvatar()
        );

        // 4. 构建返回数据
        Map<String, Object> data = new HashMap<>();
        data.put("accessToken", accessToken);   // 短效 Token
        data.put("refreshToken", refreshToken); // 长效 Token (前端需安全存储)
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
        Integer userId = BaseContext.getCurrentId();
        if(userId == null){
            throw new BusinessException("用户不存在");
        }
        user.setId(userId);
        userMapper.update(user);
        return Result.success("用户信息更新成功");
    }

    @Override
    public UserCouponListVO getUserCoupons(UserCouponListRequest request) {
        // 1. 获取当前登录用户ID
        Integer userId = BaseContext.getCurrentId();

        // 2. 根据请求状态映射数据库查询状态
        Integer dbStatus = null;
        String requestStatus = request.getStatus();
        if ("USED".equalsIgnoreCase(requestStatus)) {
            dbStatus = 1;
        } else if ("UNUSED".equalsIgnoreCase(requestStatus) || "EXPIRED".equalsIgnoreCase(requestStatus)) {
            // 查询未使用和已过期的，都需要先从db查出status=0的
            dbStatus = 0;
        }

        // 3. 启动分页
        PageHelper.startPage(request.getPage(), request.getPageSize());

        // 4. 执行数据库查询
        List<UserCouponInfo> couponInfos = userCouponMapper.findUserCouponsWithDetails(userId, dbStatus);

        // 5. 转换并计算动态状态
        List<UserCouponVO> couponVOs = couponInfos.stream()
                .map(this::convertToUserCouponVO)
                .collect(Collectors.toList());

        // 6. 如果是查询已过期，需要进行二次过滤
        if ("EXPIRED".equalsIgnoreCase(requestStatus)) {
            couponVOs = couponVOs.stream()
                    .filter(vo -> "EXPIRED".equals(vo.getStatus()))
                    .collect(Collectors.toList());
        }

        // 7. 组装分页信息 (注意：PageInfo应该基于过滤前的数据创建，以保证分页准确)
        PageInfo<UserCouponInfo> pageInfo = new PageInfo<>(couponInfos);
        PaginationVO paginationVO = new PaginationVO(
                pageInfo.getPageNum(),
                pageInfo.getPageSize(),
                pageInfo.getTotal(), // totalItems should reflect the count before filtering for "EXPIRED"
                pageInfo.getPages()
        );

        return new UserCouponListVO(paginationVO, couponVOs);
    }

    /**
     * 刷新 Token 接口
     * 利用 refreshToken 换取新的 accessToken 和 refreshToken
     */
    @Override
    public Result<Object> refreshToken(String refreshToken) {
        // 1. 基础校验
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw new BusinessException("Refresh Token 不能为空");
        }

        try {
            // 2. 解析 Token (如果过期或非法，JwtUtils 会抛异常)
            Claims claims = JwtUtils.parseToken(refreshToken);
            String userId = claims.get("userId", String.class);
            String email = claims.get("email", String.class);

            // 3. 核心校验：去 Redis 查该用户的 Refresh Token
            String redisKey = LOGIN_TOKEN_KEY_PREFIX + userId;
            String cachedRefreshToken = redisTemplate.opsForValue().get(redisKey);

            // 4. 比对：Redis 中是否存在，且是否与前端传来的一致
            // 如果不一致，说明可能账号在别处登录覆盖了，或者 Token 被注销了
            if (cachedRefreshToken == null || !cachedRefreshToken.equals(refreshToken)) {
                return Result.error("登录已失效，请重新登录",401);
            }

            // 5. 生成新的一对 Token (自动续期)
            String newAccessToken = JwtUtils.generateAccessToken(userId, email);
            String newRefreshToken = JwtUtils.generateRefreshToken(userId, email);

            // 6. 更新 Redis，重置 7 天有效期
            redisTemplate.opsForValue().set(redisKey, newRefreshToken, JwtUtils.REFRESH_TOKEN_EXPIRATION, TimeUnit.MILLISECONDS);

            // 7. 返回结果
            Map<String, Object> data = new HashMap<>();
            data.put("accessToken", newAccessToken);
            data.put("refreshToken", newRefreshToken);

            return Result.success("刷新成功", data);

        } catch (Exception e) {
            log.error("Token 刷新失败", e);
            return Result.error("无效的 Refresh Token",401);
        }
    }

    /**
     * 退出登录接口
     * 删除 Redis 中的 Token，实现服务端注销
     */
    @Override
    public Result<Object> logout() {
        // 1. 获取当前登录用户 ID (从 ThreadLocal/Context 获取)
        Integer userId = BaseContext.getCurrentId();
        if (userId == null) {
            return Result.success("已退出"); // 本来就没登录
        }

        // 2. 删除 Redis Key
        String redisKey = LOGIN_TOKEN_KEY_PREFIX + userId;
        redisTemplate.delete(redisKey);

        return Result.success("退出登录成功");
    }

    private UserCouponVO convertToUserCouponVO(UserCouponInfo info) {
        UserCouponVO vo = new UserCouponVO();
        vo.setUserCouponId(info.getId());
        vo.setTitle(info.getTitle());
        vo.setDiscountAmount(info.getDiscountAmount());
        vo.setUsageThreshold(info.getUsageThreshold());
        vo.setGrabTime(info.getGrabTime());
        vo.setUsedTime(info.getUsedTime());
        // The expiry time now comes directly from the user_coupon table
        vo.setExpiryTime(info.getExpiryDate());

        // The status calculation logic is now based on expiry_date
        if (info.getStatus() == 1) {
            vo.setStatus("USED");
        } else { // status is 0 (UNUSED in DB)
            // Check against the coupon's specific expiry date
            if (LocalDateTime.now().isAfter(info.getExpiryDate())) {
                vo.setStatus("EXPIRED");
            } else {
                vo.setStatus("UNUSED");
            }
        }
        return vo;
    }
}
