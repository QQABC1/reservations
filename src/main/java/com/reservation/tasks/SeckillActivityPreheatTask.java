//TODO 秒杀任务
//package com.reservation.tasks;
//
//import com.reservation.entity.CouponTemplate;
//import com.reservation.mapper.CouponTemplateMapper;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.data.redis.core.StringRedisTemplate;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Component;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.time.LocalDateTime;
//import java.time.ZoneId;
//import java.time.ZoneOffset;
//import java.util.Arrays;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//
///**
// * 秒杀活动预热定时任务
// * 负责在活动开始前，将数据库中的活动信息加载到Redis缓存中。
// */
//@Component
//@Slf4j
//public class SeckillActivityPreheatTask {
//
//    @Autowired
//    private CouponTemplateMapper couponTemplateMapper;
//
//    @Autowired
//    private StringRedisTemplate stringRedisTemplate;
//
//    // Redis Key 的常量定义，保持私有，便于维护
//    private static final String SECKILL_STOCK_KEY_PREFIX = "seckill:coupon:{activityId}:stock";
//    private static final String SECKILL_INFO_KEY_PREFIX = "seckill:coupon:{activityId}:info";
//    private static final String SECKILL_USERS_KEY_PREFIX = "seckill:coupon:{activityId}:users";
//
//    // 定义预热的时间窗口，例如提前5分钟
//    private static final int PREHEAT_MINUTES_AHEAD = 5;
//
//    // 定义清理的延迟时间，例如活动结束后60分钟
//    private static final int CLEANUP_MINUTES_AFTER = 60;
//
//    /**
//     * 定时任务，每分钟执行一次，用于预热即将开始的秒杀活动。
//     * fixedRate = 60000 表示上一次开始执行时间点之后60秒再执行。
//     */
//    @Scheduled(fixedRate = 6000000)
//    public void preheatUpcomingSeckillActivities() {
//        log.info("【秒杀活动预热任务】开始执行...");
//
//        LocalDateTime now = LocalDateTime.now();
//        // 计算预热扫描的时间窗口上限
//        LocalDateTime preheatWindowEnd = now.plusMinutes(PREHEAT_MINUTES_AHEAD);
//
//        // 1. 从数据库查询在未来5分钟内即将开始且尚未预热的活动
//        List<CouponTemplate> activitiesToPreheat = couponTemplateMapper.findUpcomingAndNotPreheated(now, preheatWindowEnd);
//
//        if (activitiesToPreheat.isEmpty()) {
//            log.info("【秒杀活动预热任务】扫描完成，当前无需要预热的秒杀活动。");
//            return;
//        }
//
//        log.info("【秒杀活动预热任务】发现 {} 个待预热的活动，开始处理...", activitiesToPreheat.size());
//
//        for (CouponTemplate activity : activitiesToPreheat) {
//            preheatSingleActivity(activity);
//        }
//        log.info("【秒杀活动预热任务】本轮执行完毕。");
//    }
//
//    /**
//     * 对单个活动进行预热处理，并更新数据库状态。
//     * 使用 @Transactional 确保Redis加载和数据库状态更新的原子性。
//     * @param activity 待预热的活动对象
//     */
//    @Transactional
//    public void preheatSingleActivity(CouponTemplate activity) {
//        log.info("【秒杀活动预热任务】> 正在预热活动ID: {}, 名称: '{}'", activity.getId(), activity.getTitle());
//        try {
//            // 2. 将活动库存和信息加载到 Redis
//            String stockKey = SECKILL_STOCK_KEY_PREFIX.replace("{activityId}", activity.getId().toString());
//            String infoKey = SECKILL_INFO_KEY_PREFIX.replace("{activityId}", activity.getId().toString());
//
//            // 2.1 加载库存
//            stringRedisTemplate.opsForValue().set(stockKey, activity.getTotalQuantity().toString());
//
//            // 2.2 加载活动基本信息 (开始/结束时间戳)
//            Map<String, String> activityInfo = new HashMap<>();
//            // 使用UTC秒级时间戳，通用且无时区问题
//            ZoneId systemDefaultZone = ZoneId.systemDefault();
//            activityInfo.put("startTime", String.valueOf(activity.getSeckillStartTime().atZone(systemDefaultZone).toEpochSecond()));
//            activityInfo.put("endTime", String.valueOf(activity.getSeckillEndTime().atZone(systemDefaultZone).toEpochSecond()));
//            stringRedisTemplate.opsForHash().putAll(infoKey, activityInfo);
//
//            // 3. 关键步骤：更新数据库中的预热状态为“已预热”，防止重复加载
//            couponTemplateMapper.updatePreheatStatusById(activity.getId(), 1);
//
//            log.info("【秒杀活动预热任务】> 活动ID: {} 预热成功！", activity.getId());
//
//        } catch (Exception e) {
//            // 如果发生异常，由于@Transactional的存在，数据库状态不会被更新，任务下次执行时会重试。
//            log.error("【秒杀活动预热任务】> 预热活动ID: {} 时发生严重错误，将在此次事务中回滚: {}", activity.getId(), e.getMessage(), e);
//        }
//    }
//
//    /**
//     * 定时任务，每小时执行一次，用于清理已结束的秒杀活动的Redis缓存。
//     * cron = "0 0 * * * ?" 表示每个整点执行。
//     */
//    @Scheduled(cron = "0 0 * * * ?")
//    public void cleanupEndedSeckillActivities() {
//        log.info("【秒杀活动清理任务】开始执行...");
//
//        // 计算清理的时间阈值，例如当前时间1小时前的活动
//        LocalDateTime cleanupThreshold = LocalDateTime.now().minusMinutes(CLEANUP_MINUTES_AFTER);
//
//        // 1. 从数据库查询已结束超过1小时且未被清理的活动
//        List<CouponTemplate> activitiesToCleanup = couponTemplateMapper.findEndedAndNotCleanedUp(cleanupThreshold);
//
//        if (activitiesToCleanup.isEmpty()) {
//            log.info("【秒杀活动清理任务】扫描完成，当前无需要清理的秒杀活动。");
//            return;
//        }
//
//        log.info("【秒杀活动清理任务】发现 {} 个待清理的活动，开始处理...", activitiesToCleanup.size());
//
//        for (CouponTemplate activity : activitiesToCleanup) {
//            cleanupSingleActivity(activity);
//        }
//        log.info("【秒杀活动清理任务】本轮执行完毕。");
//    }
//
//    /**
//     * 对单个已结束的活动进行缓存清理，并更新数据库状态。
//     * 使用 @Transactional 确保Redis清理和数据库状态更新的原子性。
//     * @param activity 待清理的活动对象
//     */
//    @Transactional
//    public void cleanupSingleActivity(CouponTemplate activity) {
//        log.info("【秒杀活动清理任务】> 正在清理活动ID: {}, 名称: '{}'", activity.getId(), activity.getTitle());
//        try {
//            // 2. 构造需要删除的 Redis Keys
//            String activityIdStr = activity.getId().toString();
//            String stockKey = SECKILL_STOCK_KEY_PREFIX.replace("{activityId}", activityIdStr);
//            String infoKey = SECKILL_INFO_KEY_PREFIX.replace("{activityId}", activityIdStr);
//            String userSetKey = SECKILL_USERS_KEY_PREFIX.replace("{activityId}", activityIdStr);
//
//            // 3. 使用 DEL 命令一次性删除所有相关的Key
//            stringRedisTemplate.delete(Arrays.asList(stockKey, infoKey, userSetKey));
//
//            // 4. 关键步骤：更新数据库中的清理状态为“已清理”，防止重复操作
//            couponTemplateMapper.updateCleanupStatusById(activity.getId(), 1);
//
//            log.info("【秒杀活动清理任务】> 活动ID: {} 的Redis缓存清理成功！", activity.getId());
//
//        } catch (Exception e) {
//            // 如果发生异常，由于@Transactional的存在，数据库状态不会被更新，任务下次执行时会重试。
//            log.error("【秒杀活动清理任务】> 清理活动ID: {} 时发生严重错误，将在此次事务中回滚: {}", activity.getId(), e.getMessage(), e);
//        }
//    }
//}
