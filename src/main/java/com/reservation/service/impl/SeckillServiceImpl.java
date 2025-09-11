package com.reservation.service.impl;

import com.reservation.exception.BusinessException;
import com.reservation.service.SeckillService;
import com.reservation.utils.BaseContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
public class SeckillServiceImpl implements SeckillService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private RedisScript<Long> seckillScript;

    private static final String SECKILL_STOCK_KEY_PREFIX = "seckill:coupon:{activityId}:stock";
    private static final String SECKILL_USERS_KEY_PREFIX = "seckill:coupon:{activityId}:users";
    private static final String SECKILL_ORDERS_STREAM_KEY = "seckill:orders:pending";

    @Override
    public void grabCoupon(Long activityId) {
        // 从 ThreadLocal 获取用户ID
        Integer userId = BaseContext.getCurrentId();

        String stockKey = SECKILL_STOCK_KEY_PREFIX.replace("{activityId}", activityId.toString());
        String userSetKey = SECKILL_USERS_KEY_PREFIX.replace("{activityId}", activityId.toString());

        Long result = stringRedisTemplate.execute(
                seckillScript,
                Collections.list(Collections.enumeration(java.util.Arrays.asList(stockKey, userSetKey))),
                userId.toString()
        );

        if (result == null) {
            throw new BusinessException("秒杀系统异常，请稍后再试！");
        }

        int r = result.intValue();
        if (r == 0) {
            throw new BusinessException("您已经抢到过了，把机会留给别人吧！");
        }
        if (r == -1) {
            throw new BusinessException("很遗憾，优惠券已被抢光！");
        }
        if (r == 1) {
            // 抢购成功，发送异步消息
            Map<String, String> message = new HashMap<>();
            message.put("userId", userId.toString());
            message.put("activityId", activityId.toString());
            message.put("grabTime", String.valueOf(System.currentTimeMillis()));

            stringRedisTemplate.opsForStream().add(SECKILL_ORDERS_STREAM_KEY, message);
        }
    }
}