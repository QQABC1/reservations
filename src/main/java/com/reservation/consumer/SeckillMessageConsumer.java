package com.reservation.consumer;

import com.reservation.entity.CouponTemplate;
import com.reservation.entity.UserCoupon;
import com.reservation.mapper.CouponTemplateMapper;
import com.reservation.mapper.UserCouponMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

@Component
public class SeckillMessageConsumer implements StreamListener<String, MapRecord<String, String, String>> {

    private static final Logger log = LoggerFactory.getLogger(SeckillMessageConsumer.class);

    @Autowired
    private UserCouponMapper userCouponMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private CouponTemplateMapper couponTemplateMapper;

    @Override
    public void onMessage(MapRecord<String, String, String> message) {
        Map<String, String> value = message.getValue();
        log.info("接收到秒杀成功消息: {}", value);

        try {
            Integer userId = Integer.parseInt(value.get("userId"));
            Long activityId = Long.parseLong(value.get("activityId"));
            long grabTimeMillis = Long.parseLong(value.get("grabTime"));

            CouponTemplate template = couponTemplateMapper.findById(activityId); // Assuming you have a findById method
            if (template == null || template.getValidDays() == null) {
                // Log an error, could not process
                // log.error("Cannot create coupon. Template or valid_days not found for activityId: {}", activityId);
                return;
            }
            UserCoupon userCoupon = new UserCoupon();
            userCoupon.setUserId(userId);
            userCoupon.setCouponTemplateId(activityId);
            userCoupon.setStatus(0); // 0:未使用
            userCoupon.setGrabTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(grabTimeMillis), ZoneId.systemDefault()));
            // 3. Calculate and set the expiry_date
            LocalDateTime grabDateTime = userCoupon.getGrabTime();
            LocalDateTime expiryDateTime = grabDateTime.plusDays(template.getValidDays());
            userCoupon.setExpiryDate(expiryDateTime);

            // 手动确认消息 (ACK)，通知Stream该消息已被成功处理
            stringRedisTemplate.opsForStream().acknowledge(message.getStream(), "seckill-group", message.getId());
            log.info("用户 {} 的优惠券已成功入库，消息ACK完成。", userId);

        } catch (Exception e) {
            log.error("处理秒杀成功消息失败: {}, 错误: {}", message, e.getMessage());
            // 此处可以添加重试逻辑或将失败消息记录到死信队列
        }
    }
}