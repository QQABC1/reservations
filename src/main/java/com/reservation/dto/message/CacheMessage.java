package com.reservation.dto.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CacheMessage implements Serializable {
    private String cacheName; // 缓存名称，如 "hotel"
    private Object key;       // 缓存Key，如 101
    private String senderId;  // 发送消息的实例ID（防止自己收到自己的消息重复处理）
}