package com.reservation.service.impl;

import com.reservation.dto.request.ActivityListRequest;
import com.reservation.entity.CouponTemplate;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.CouponTemplateMapper;
import com.reservation.service.SeckillService;
import com.reservation.utils.BaseContext;
import com.reservation.vo.ActivityListVO;
import com.reservation.vo.ActivityVO;
import com.reservation.vo.PaginationVO;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class SeckillServiceImpl implements SeckillService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private RedissonClient redissonClient; // 注入 Redisson 客户端

    @Autowired
    private CouponTemplateMapper couponTemplateMapper;

    // Redis Key 常量定义
    private static final String SECKILL_STOCK_KEY_PREFIX = "seckill:coupon:{activityId}:stock";
    private static final String SECKILL_USERS_KEY_PREFIX = "seckill:coupon:{activityId}:users";
    private static final String SECKILL_INFO_KEY_PREFIX = "seckill:coupon:{activityId}:info";
    private static final String SECKILL_ORDERS_STREAM_KEY = "seckill:orders:pending";
    private static final String LOCK_KEY_PREFIX = "lock:seckill:activity:"; // 分布式锁的Key前缀

    @Override
    public void grabCoupon(Long activityId) {
        // 1. 前置校验：活动是否存在、是否在时间窗口内 (这部分逻辑保持不变)
        checkActivityStatus(activityId);

        // 从 ThreadLocal 获取用户ID
        Integer userId = BaseContext.getCurrentId();

        // 2. 创建与活动ID绑定的分布式锁
        RLock lock = redissonClient.getLock(LOCK_KEY_PREFIX + activityId);

        try {
            // 3. 尝试获取锁
            // waitTime: 0, leaseTime: -1 (默认30s，由看门狗续期)
            // 意味着不等待，拿不到锁就立即返回失败，避免线程堆积
            boolean isLockAcquired = lock.tryLock(0, -1, TimeUnit.SECONDS);

            // 4. 判断是否成功获取锁
            if (!isLockAcquired) {
                // 没有获取到锁，说明此刻有其他用户正在抢购，直接返回“繁忙”提示
                throw new BusinessException("系统繁忙，请稍后再试！");
            }

            // --- 成功获取锁，进入临界区 ---
            // 5. 在临界区内，执行业务逻辑（原Lua脚本中的所有操作）
            // 5.1 检查用户是否重复抢购
            String userSetKey = SECKILL_USERS_KEY_PREFIX.replace("{activityId}", activityId.toString());
            if (Boolean.TRUE.equals(stringRedisTemplate.opsForSet().isMember(userSetKey, userId.toString()))) {
                throw new BusinessException("您已经抢到过了，把机会留给别人吧！");
            }

            // 5.2 检查库存
            String stockKey = SECKILL_STOCK_KEY_PREFIX.replace("{activityId}", activityId.toString());
            String stockStr = stringRedisTemplate.opsForValue().get(stockKey);
            if (stockStr == null || Integer.parseInt(stockStr) <= 0) {
                throw new BusinessException("很遗憾，优惠券已被抢光！");
            }

            // 5.3 扣减库存
            stringRedisTemplate.opsForValue().decrement(stockKey);

            // 5.4 将用户ID加入成功名单
            stringRedisTemplate.opsForSet().add(userSetKey, userId.toString());

            // 5.5 发送异步消息到Stream
            Map<String, String> message = new HashMap<>();
            message.put("userId", userId.toString());
            message.put("activityId", activityId.toString());
            message.put("grabTime", String.valueOf(System.currentTimeMillis()));
            stringRedisTemplate.opsForStream().add(SECKILL_ORDERS_STREAM_KEY, message);
            // --- 临界区结束 ---

        } catch (InterruptedException e) {
            // 线程在等待锁的过程中被中断
            Thread.currentThread().interrupt();
            throw new BusinessException("系统异常，抢购中断");
        } finally {
            // 6. 释放锁 (无论业务成功与否，都必须在finally块中释放)
            // 只有在当前线程持有锁的情况下才进行解锁操作
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public ActivityListVO getActivities(ActivityListRequest request) {
        // 1. 参数校验
        if (request.getPage() <= 0) {
            request.setPage(1);
        }
        if (request.getPageSize() <= 0) {
            request.setPageSize(10);
        }

        // 2. 启动分页
        PageHelper.startPage(request.getPage(), request.getPageSize());

        // 3. 从数据库查询活动基础信息
        List<CouponTemplate> templates = couponTemplateMapper.findActiveActivities(request.getStatus());
        PageInfo<CouponTemplate> pageInfo = new PageInfo<>(templates);

        // 4. 组装VO，结合Redis获取实时库存
        List<ActivityVO> activityVOs = templates.stream()
                .map(this::convertToActivityVO)
                .collect(Collectors.toList());

        // 5. 组装分页信息
        PaginationVO paginationVO = new PaginationVO(
                pageInfo.getPageNum(),
                pageInfo.getPageSize(),
                pageInfo.getTotal(),
                pageInfo.getPages()
        );

        return new ActivityListVO(paginationVO, activityVOs);
    }

    /**
     * Helper method to convert Entity to VO and enrich with Redis data.
     */
    private ActivityVO convertToActivityVO(CouponTemplate template) {
        ActivityVO vo = new ActivityVO();
        // --- 手动映射所有属性 ---
        vo.setActivityId(template.getId());
        vo.setTitle(template.getTitle());
        vo.setDiscountAmount(template.getDiscountAmount());
        vo.setUsageThreshold(template.getUsageThreshold());
        vo.setTotalQuantity(template.getTotalQuantity());

        // 关键修复：手动将 template 的 seckillStartTime 赋值给 vo 的 startTime
        vo.setStartTime(template.getSeckillStartTime());
        vo.setEndTime(template.getSeckillEndTime());

        // 4.1 获取实时库存
        String stockKey = "seckill:coupon:" + template.getId() + ":stock";
        String stockStr = stringRedisTemplate.opsForValue().get(stockKey);
        // 如果Redis中没有库存信息（例如活动刚创建还未预热），则显示为0
        vo.setStockLeft(stockStr != null ? Integer.parseInt(stockStr) : 0);

        // 4.2 动态计算状态
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(template.getSeckillStartTime())) {
            vo.setStatus("UPCOMING");
        } else if (now.isAfter(template.getSeckillEndTime())) {
            vo.setStatus("ENDED");
        } else {
            vo.setStatus("IN_PROGRESS");
        }

        return vo;
    }

    /**
     * 校验秒杀活动的状态 (此方法保持不变)
     * @param activityId 活动ID
     */
    private void checkActivityStatus(Long activityId) {
        String infoKey = SECKILL_INFO_KEY_PREFIX.replace("{activityId}", activityId.toString());
        Map<Object, Object> activityInfo = stringRedisTemplate.opsForHash().entries(infoKey);
        if (activityInfo.isEmpty()) {
            throw new BusinessException("秒杀活动不存在或尚未开始");
        }
        String startTimeStr = (String) activityInfo.get("startTime");
        String endTimeStr = (String) activityInfo.get("endTime");
        if (startTimeStr == null || endTimeStr == null) {
            throw new BusinessException("活动信息异常，请联系管理员");
        }
        long startTime = Long.parseLong(startTimeStr);
        long endTime = Long.parseLong(endTimeStr);
        long now = Instant.now().getEpochSecond();
        if (now < startTime) {
            throw new BusinessException("秒杀活动尚未开始");
        }
        if (now > endTime) {
            throw new BusinessException("秒杀活动已经结束");
        }
    }
}