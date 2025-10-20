package com.reservation.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserCouponInfo {
    // Fields from user_coupon
    private Long id;
    private Integer userId;
    private Long couponTemplateId;
    private Integer status;
    private LocalDateTime grabTime;
    private LocalDateTime usedTime;
    private LocalDateTime expiryDate;

    // Fields from coupon_template
    private String title;
    private BigDecimal discountAmount;
    private BigDecimal usageThreshold;
}