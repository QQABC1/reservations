package com.reservation.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class Order {

    private Integer id;

    private Integer userId; // 关联用户ID

    private String userName;

    private String userPhone;

    private Integer hotelId; // 关联酒店ID

    private Integer roomTypeId; // 关联房型ID

    private Integer roomId; // 关联房间ID

    private OrderStatus status;

    private BigDecimal amount;

    private LocalDate dateFrom;

    private LocalDate dateTo;

    private LocalDateTime createdAt;

    // 订单状态枚举
    public enum OrderStatus {
        PENDING_PAYMENT,  // 待支付
        BOOKED,           // 已预订
        CANCELLED,        // 已取消
        COMPLETED         // 新增：已完成（用户完成入住后，订单状态更新为此）
    }





    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
    