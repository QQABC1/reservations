package com.reservation.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCoupon {
    // 记录唯一ID（对应BIGINT类型）
    private Long id;

    // 关联的用户ID（对应BIGINT类型）
    private Integer userId;

    // 关联的优惠券模板ID（对应BIGINT类型）
    private Long couponTemplateId;

    // 优惠券状态（0:未使用, 1:已使用, 2:已过期）（对应TINYINT类型）
    private Integer status;

    // 用户成功抢到优惠券的时间（对应DATETIME类型）
    private LocalDateTime grabTime;

    // 优惠券被使用的时间（可空，对应DATETIME类型）
    private LocalDateTime usedTime;

    // 记录创建时间（对应TIMESTAMP类型）
    private LocalDateTime createdAt;

    // 记录更新时间（对应TIMESTAMP类型）
    private LocalDateTime updatedAt;

    private LocalDateTime expiryDate;
}