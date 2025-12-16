package com.reservation.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.reservation.config.cache.MultiLevelCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class MultiLevelCacheConfig {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();

        // 这里我们手动创建针对不同业务场景的 Cache 实例
        // 比如：针对酒店详情的缓存
        MultiLevelCache hotelCache = new MultiLevelCache(
                "hotel", // 缓存名称，对应 @Cacheable(value = "hotel")
                redisTemplate,
                createCaffeineCache(100, 60), // 本地缓存：最大100个，60秒过期
                3600 // Redis 缓存：1小时过期
        );

        // 如果有其他业务，比如房型，可以再 new 一个
        MultiLevelCache roomTypeCache = new MultiLevelCache(
                "roomType",
                redisTemplate,
                createCaffeineCache(500, 300), // 本地：最大500个，5分钟过期
                7200 // Redis：2小时过期
        );

        cacheManager.setCaches(Arrays.asList(hotelCache, roomTypeCache));
        return cacheManager;
    }

    /**
     * 创建 Caffeine 本地缓存实例的工厂方法
     */
    private com.github.benmanes.caffeine.cache.Cache<Object, Object> createCaffeineCache(int maxSize, int expireSeconds) {
        return Caffeine.newBuilder()
                .initialCapacity(10)
                .maximumSize(maxSize)
                .expireAfterWrite(expireSeconds, TimeUnit.SECONDS)
                .recordStats() // 开启统计，面试可以说可以通过 JMX 监控命中率
                .build();
    }
}