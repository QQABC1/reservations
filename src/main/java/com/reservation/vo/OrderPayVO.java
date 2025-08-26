package com.reservation.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单支付成功响应VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderPayVO {
    
    /**
     * 订单ID
     */
    private Integer orderId;
    
    /**
     * 订单状态
     */
    private String status;
    
    /**
     * 房间ID（如果分配了房间）
     */
    private Integer roomId;
    
    /**
     * 支付时间
     */
    private String payTime;
} 