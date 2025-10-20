package com.reservation.mapper;

import com.reservation.dto.UserCouponInfo;
import com.reservation.entity.UserCoupon;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserCouponMapper {
    @Insert("INSERT INTO user_coupon (user_id, coupon_template_id, status, grab_time, created_at, updated_at) " +
            "VALUES (#{userId}, #{couponTemplateId}, #{status}, #{grabTime}, NOW(), NOW())")
    void insert(UserCoupon userCoupon);

    /**
     * 根据用户ID和状态查询优惠券关联信息
     * @param userId 用户ID
     * @param status 数据库中的状态 (0, 1)
     * @return 关联了模板信息的优惠券列表
     */
    List<UserCouponInfo> findUserCouponsWithDetails(@Param("userId") Integer userId, @Param("status") Integer status);
}