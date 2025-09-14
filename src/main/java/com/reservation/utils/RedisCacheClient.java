package com.reservation.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.reservation.vo.HotelListVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Slf4j
@Component
public class RedisCacheClient {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    // Jackson ObjectMapper for JSON serialization/deserialization
    private static final ObjectMapper MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    // 线程池，用于执行缓存重建任务
    private static final ExecutorService CACHE_REBUILD_EXECUTOR = Executors.newFixedThreadPool(10);

    // Redis 锁的前缀
    private static final String LOCK_KEY_PREFIX = "lock:hotel:";

    /**
     * 将任意Java对象序列化为json并存储在string类型的key中，并且可以指定逻辑过期时间
     * @param key
     * @param value
     * @param time
     * @param unit
     */
    public <T> void setWithLogicalExpire(String key, T value, Long time, TimeUnit unit) {
        RedisData<T> redisData = new RedisData<>();
        redisData.setData(value);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(unit.toSeconds(time)));
        try {
            stringRedisTemplate.opsForValue().set(key, MAPPER.writeValueAsString(redisData));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 根据指定的key查询缓存，并反序列化为指定类型，利用逻辑过期解决缓存击穿问题
     * @param key
     * @param type
     * @param dbFallback    数据库查询逻辑
     * @param time
     * @param unit
     * @param <T>
     * @param <ID>
     * @return
     */
    public <T, ID> T queryWithLogicalExpire(
            String key, Class<T> type, Function<ID, T> dbFallback, ID id, Long time, TimeUnit unit) {

        // 1. 从redis查询商铺缓存
        String json = stringRedisTemplate.opsForValue().get(key);

        // 2. 判断是否存在
        if (json == null || json.isEmpty()) {
            // 缓存未命中，直接返回null。逻辑过期方案通常需要缓存预热。
            return null;
        }

        // 3. 命中，需要先把json反序列化为对象
        RedisData<T> redisData;
        try {
            redisData = MAPPER.readValue(json, MAPPER.getTypeFactory().constructParametricType(RedisData.class, type));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        T data = redisData.getData();
        LocalDateTime expireTime = redisData.getExpireTime();

        // 4. 判断是否逻辑过期
        if (expireTime.isAfter(LocalDateTime.now())) {
            // 4.1. 未过期，直接返回酒店信息
            return data;
        }

        // 4.2. 已过期，需要缓存重建
        // 5. 缓存重建
        // 5.1. 获取互斥锁
        String lockKey = LOCK_KEY_PREFIX + key;
        boolean isLock = tryLock(lockKey);

        // 5.2. 判断是否获取锁成功
        if (isLock) {
            log.info("获取锁成功，准备重建缓存: {}", key);
            // 5.3. 成功，开启独立线程，实现缓存重建
            CACHE_REBUILD_EXECUTOR.submit(() -> {
                try {
                    // 查询数据库
                    T newData = dbFallback.apply(id);
                    // 重建缓存
                    this.setWithLogicalExpire(key, newData, time, unit);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    // 释放锁
                    unlock(lockKey);
                }
            });
        }

        // 5.4. 返回过期的酒店信息
        return data;
    }

    private boolean tryLock(String key) {
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(flag);
    }

    private void unlock(String key) {
        stringRedisTemplate.delete(key);
    }
}