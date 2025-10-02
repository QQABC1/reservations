package com.reservation.consumer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class OrderCreationConsumer implements StreamListener<String, MapRecord<String, String, String>> {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    // ZSet Key for our delay queue
    private static final String ORDER_DELAY_QUEUE_KEY = "order:delay:queue";

    @Override
    public void onMessage(MapRecord<String, String, String> message) {
        Map<String, String> value = message.getValue();
        log.info("【订单创建消费者】接收到新订单消息: {}", value);

        try {
            String orderId = value.get("orderId");
            // 默认15分钟超时
            long paymentTimeoutMinutes = Long.parseLong(value.getOrDefault("paymentTimeoutMinutes", "15"));

            // 计算订单的到期时间戳（毫秒）
            long expirationTime = System.currentTimeMillis() + paymentTimeoutMinutes * 60 * 1000;

            // 将 orderId 加入 ZSet，以到期时间戳为 score
            stringRedisTemplate.opsForZSet().add(ORDER_DELAY_QUEUE_KEY, orderId, expirationTime);

            log.info("【订单创建消费者】已将订单ID: {} 加入延迟队列，到期时间戳: {}", orderId, expirationTime);

            // 消息确认 (ACK)
            stringRedisTemplate.opsForStream().acknowledge(message.getStream(), "order-create-group", message.getId());

        } catch (Exception e) {
            log.error("【订单创建消费者】处理新订单消息失败: {}", message, e);
        }
    }
}