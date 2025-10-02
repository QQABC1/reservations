package com.reservation.consumer;

import com.reservation.service.OrderService; // 假设释放库存的逻辑也在OrderService
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
public class StockReleaseConsumer implements StreamListener<String, MapRecord<String, String, String>> {

    @Autowired
    private OrderService orderService;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public void onMessage(MapRecord<String, String, String> message) {
        Map<String, String> value = message.getValue();
        log.info("【库存释放消费者】接收到订单取消消息: {}", value);

        try {
            Long orderId = Long.parseLong(value.get("orderId"));

            // 调用业务层执行库存释放逻辑
            orderService.releaseStockForOrder(orderId);

            // 消息确认 (ACK)
            stringRedisTemplate.opsForStream().acknowledge(message.getStream(), "stock-release-group", message.getId());

        } catch (Exception e) {
            log.error("【库存释放消费者】处理订单取消消息失败: {}", message, e);
        }
    }
}