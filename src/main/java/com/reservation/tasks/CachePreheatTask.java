//package com.reservation.tasks;
//
//import com.reservation.service.impl.HotelServiceImpl;
//import com.reservation.utils.RedisCacheClient;
//import com.reservation.vo.HotelListVO;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.ApplicationArguments;
//import org.springframework.boot.ApplicationRunner;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Component;
//
//import java.util.Arrays;
//import java.util.List;
//import java.util.concurrent.TimeUnit;
//
//@Component
//@Slf4j
//public class CachePreheatTask implements ApplicationRunner {
//
//    @Autowired
//    private HotelServiceImpl hotelService;
//
//    @Autowired
//    private RedisCacheClient redisCacheClient;
//
//    @Override
//    public void run(ApplicationArguments args) throws Exception {
//        log.info("项目启动完成，开始执行首次缓存预热任务...");
//        preheatDefaultHotelList();
//        preheatHotHotelLists();
//    }
//
//    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行
//    public void scheduledPreheat() {
//        log.info("开始执行定时缓存预热任务...");
//        preheatDefaultHotelList();
//        preheatHotHotelLists();
//    }
//
//    /**
//     * 预热首页默认（不选城市）的酒店列表缓存
//     */
//    private void preheatDefaultHotelList() {
//        log.info("开始预热【首页默认】酒店列表...");
//        try {
//            // 模拟一个真实的、最常见的首页请求
//            String city = null;
//            Integer page = 1;
//            Integer perPage = 10;
//            String keyword = null;
//            String sortBy = null;
//            String sortOrder = "desc"; // 显式地使用默认值 "desc"// 在 queryHotelListFromDB 内部会默认处理为 "desc"
//
//            // 1. 生成缓存Key
//            String cacheKey = buildCacheKey(city, page, perPage, keyword, sortBy, sortOrder);
//
//            // 2. 调用数据库查询方法
//            HotelListVO hotelListVO = hotelService.queryHotelListFromDB(keyword, page, perPage, city, sortBy, sortOrder);
//
//            // 3. 写入缓存
//            writeToCache(cacheKey, hotelListVO, "【首页默认】");
//
//        } catch (Exception e) {
//            log.error("【首页默认】酒店列表缓存预热失败！", e);
//        }
//    }
//
//
//    /**
//     * 预热热门城市的酒店列表缓存
//     */
//    private void preheatHotHotelLists() {
//        log.info("开始预热【热门城市】酒店列表...");
//        List<String> hotCities = Arrays.asList("北京", "上海", "广州", "深圳", "成都");
//
//        try {
//            for (String city : hotCities) {
//                // 模拟访问每个热门城市的第一页
//                Integer page = 1;
//                Integer perPage = 10;
//                String keyword = null;
//                String sortBy = null;
//                String sortOrder = "desc"; // 显式地使用默认值 "desc"
//
//                // 1. 生成缓存Key
//                String cacheKey = buildCacheKey(city, page, perPage, keyword, sortBy, sortOrder);
//
//                // 2. 调用数据库查询
//                HotelListVO hotelListVO = hotelService.queryHotelListFromDB(keyword, page, perPage, city, sortBy, sortOrder);
//
//                // 3. 写入缓存
//                writeToCache(cacheKey, hotelListVO, "城市 '" + city + "'");
//
//                // 避免瞬间给数据库太大压力
//                Thread.sleep(500);
//            }
//        } catch (Exception e) {
//            log.error("【热门城市】酒店列表缓存预热任务执行失败！", e);
//        }
//    }
//
//    /**
//     * 辅助方法：统一生成缓存Key，确保与业务逻辑一致
//     */
//    private String buildCacheKey(String city, Integer page, Integer perPage, String keyword, String sortBy, String sortOrder) {
//        // 这个 key 的生成逻辑必须与 HotelServiceImpl 中的完全一致
//        return HotelServiceImpl.CACHE_HOTEL_LIST_KEY_PREFIX +
//                city + ":" + page + ":" + perPage + ":" + keyword + ":" + sortBy + ":" + sortOrder;
//    }
//
//    /**
//     * 辅助方法：将数据写入缓存并记录日志
//     */
//    private void writeToCache(String cacheKey, HotelListVO hotelListVO, String logPrefix) {
//        if (hotelListVO != null && hotelListVO.getItems() != null && !hotelListVO.getItems().isEmpty()) {
//            redisCacheClient.setWithLogicalExpire(
//                    cacheKey,
//                    hotelListVO,
//                    HotelServiceImpl.CACHE_HOTEL_LIST_TTL,
//                    TimeUnit.MINUTES
//            );
//            log.info("成功预热 {} 的酒店列表缓存, Key: {}", logPrefix, cacheKey);
//        } else {
//            log.warn("预热 {} 时未从数据库查询到数据。", logPrefix);
//        }
//    }
//}