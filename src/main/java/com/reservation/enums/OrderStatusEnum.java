package com.reservation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

// 订单状态枚举：统一管理订单可能的状态
@Getter
@AllArgsConstructor
public enum OrderStatusEnum {
    PENDING_PAYMENT(1, "待支付"),
    BOOKED(2, "已预订"),
    CANCELLED(3, "已取消"),
    COMPLETED(4, "已完成");

    private final Integer code; // 数据库存储的状态码
    private final String desc;  // 状态描述（用于前端展示）

    // 根据状态码获取描述（方便前端展示）
    public static String getDescByCode(Integer code) {
        for (OrderStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status.desc;
            }
        }
        return "未知状态";
    }
}
    