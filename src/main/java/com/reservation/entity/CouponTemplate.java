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
public class CouponTemplate {
    // 优惠券模板唯一ID（对应BIGINT类型）
    private Long id;

    // 优惠券标题（对应VARCHAR类型）
    private String title;

    // 优惠券抵扣金额（对应DECIMAL类型）
    private BigDecimal discountAmount;

    // 使用门槛（对应DECIMAL类型）
    private BigDecimal usageThreshold;

    // 总发行量（对应INT类型）
    private Integer totalQuantity;

    // 秒杀开始时间（对应DATETIME类型）
    private LocalDateTime seckillStartTime;

    // 秒杀结束时间（对应DATETIME类型）
    private LocalDateTime seckillEndTime;

    // 记录创建时间（对应TIMESTAMP类型）
    private LocalDateTime createdAt;

    // 记录更新时间（对应TIMESTAMP类型）
    private LocalDateTime updatedAt;
    //对应数据库中的 `preheat_status` TINYINT 列
    private Integer preheatStatus;

    // 对应数据库中的 `cleanup_status` TINYINT 列
    private Integer cleanupStatus;

    private Integer validDays;
}