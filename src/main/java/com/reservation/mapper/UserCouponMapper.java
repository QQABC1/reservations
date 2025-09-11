package com.reservation.mapper;

import com.reservation.entity.UserCoupon;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserCouponMapper {
    @Insert("INSERT INTO user_coupon (user_id, coupon_template_id, status, grab_time, created_at, updated_at) " +
            "VALUES (#{userId}, #{couponTemplateId}, #{status}, #{grabTime}, NOW(), NOW())")
    void insert(UserCoupon userCoupon);
}