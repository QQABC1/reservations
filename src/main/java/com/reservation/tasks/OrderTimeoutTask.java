package com.reservation.tasks;

import com.reservation.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@Slf4j
public class OrderTimeoutTask {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private OrderService orderService; // 需要在OrderService中实现取消逻辑

    private static final String ORDER_DELAY_QUEUE_KEY = "order:delay:queue";

    /**
     * 每10秒执行一次，扫描处理超时的订单
     */
    @Scheduled(fixedRate = 10000)
    public void handleTimeoutOrders() {
        try {
            // 1. 查询ZSet中所有到期的订单 (score <= 当前时间戳)
            long now = System.currentTimeMillis();
            Set<String> expiredOrderIds = stringRedisTemplate.opsForZSet().rangeByScore(ORDER_DELAY_QUEUE_KEY, 0, now);

            if (expiredOrderIds == null || expiredOrderIds.isEmpty()) {
                return; // 没有超时的订单
            }

            log.info("【订单超时任务】发现 {} 个超时订单，准备处理...", expiredOrderIds.size());

            for (String orderIdStr : expiredOrderIds) {
                // 2. 从ZSet中移除，防止被重复处理
                // ZREM返回成功移除的数量，如果>0说明我们成功抢到了这个处理任务
                Long removedCount = stringRedisTemplate.opsForZSet().remove(ORDER_DELAY_QUEUE_KEY, orderIdStr);

                if (removedCount != null && removedCount > 0) {
                    // 3. 调用业务层执行订单取消逻辑
                    log.info("【订单超时任务】正在处理超时订单ID: {}", orderIdStr);
                    orderService.cancelOrderIfPending(Long.parseLong(orderIdStr));
                }
            }
        } catch (Exception e) {
            log.error("【订单超时任务】执行失败", e);
        }
    }
}