package com.reservation.config.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.reservation.dto.message.CacheMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.support.AbstractValueAdaptingCache;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;

/**
 * 自定义多级缓存实现类
 * 继承 AbstractValueAdaptingCache 是为了利用 Spring 的空值处理机制 (Null Value Pattern)
 */
@Slf4j
public class MultiLevelCache extends AbstractValueAdaptingCache {

    private final String name;
    private final RedisTemplate<String, Object> redisTemplate;
    private final Cache<Object, Object> caffeineCache;
    private final long redisExpireSeconds; // Redis 过期时间

    // 亮点：定义 Redis 广播的主题名称
    public static final String CACHE_PUBLISH_TOPIC = "cache:redis:caffeine:topic";
    // 亮点：当前实例的唯一标识，用于区分消息来源
    public static final String INSTANCE_ID = UUID.randomUUID().toString();

    public MultiLevelCache(String name, RedisTemplate<String, Object> redisTemplate, Cache<Object, Object> caffeineCache, long redisExpireSeconds) {
        super(true);
        this.name = name;
        this.redisTemplate = redisTemplate;
        this.caffeineCache = caffeineCache;
        this.redisExpireSeconds = redisExpireSeconds;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public Object getNativeCache() {
        return this;
    }

    /**
     * 核心查询逻辑：L1 -> L2 -> 回填 L1
     */
    @Override
    protected Object lookup(Object key) {
        // 1. 查询一级缓存 (Caffeine)
        Object value = caffeineCache.getIfPresent(key);
        if (value != null) {
             log.info("一级缓存(Caffeine)命中: key={}", key);
            return value;
        }

        // 2. 查询二级缓存 (Redis)
        String redisKey = getRedisKey(key);
        value = redisTemplate.opsForValue().get(redisKey);

        if (value != null) {
             log.info("二级缓存(Redis)命中: key={}, 回填一级缓存", key);
            // 3. 关键点：Redis 命中后，回填到 Caffeine，以便下次直接从本地读取
            caffeineCache.put(key, value);
        }

        return value;
    }

    /**
     * 写入逻辑：双写
     */
    @Override
    public void put(Object key, Object value) {
        // 1. 写入二级缓存 (Redis)
        String redisKey = getRedisKey(key);
        // value 可能是 Spring 包装的 NullValue，需要处理
        Object cacheValue = (value == null) ? null : fromStoreValue(value);

        if (redisExpireSeconds > 0) {
            redisTemplate.opsForValue().set(redisKey, cacheValue, redisExpireSeconds, TimeUnit.SECONDS);
        } else {
            redisTemplate.opsForValue().set(redisKey, cacheValue);
        }

        // 2. 写入一级缓存 (Caffeine)
        // 注意：Caffeine 的过期时间在创建 Cache 实例时配置
        if (value != null) {
            caffeineCache.put(key, value);
        }
    }

    /**
     * 改造后的驱逐逻辑：双删 + 广播
     */
    @Override
    public void evict(Object key) {
        // 1. 删除 Redis (分布式缓存)
        redisTemplate.delete(getRedisKey(key));

        // 2. 删除 本地 (当前节点)
        caffeineCache.invalidate(key);

        // 3. 亮点：发送广播消息，通知其他节点清理它们的本地缓存
        CacheMessage message = new CacheMessage(this.name, key, INSTANCE_ID);
        redisTemplate.convertAndSend(CACHE_PUBLISH_TOPIC, message);

        log.info("执行缓存删除并广播: cache={}, key={}", name, key);
    }
    /**
     * 新增：仅清理本地缓存 (供监听器调用)
     */
    public void clearLocal(Object key) {
        log.info("接收到广播，清理本地缓存: cache={}, key={}", name, key);
        caffeineCache.invalidate(key);
    }

    @Override
    public void clear() {
        // 清空所有 (慎用)
        // TODO这里需要扫描 Redis 的 key 进行删除，实现较复杂，暂时只清空本地
        caffeineCache.invalidateAll();
    }

    @Override
    public <T> T get(Object key, Callable<T> valueLoader) {
        // Spring Cache 的高级用法，处理 Sync 模式，这里简单实现
        Object value = lookup(key);
        if (value != null) {
            return (T) value;
        }
        // 如果都没命中，执行数据库查询（valueLoader.call()）
        try {
            T loadedValue = valueLoader.call();
            put(key, loadedValue);
            return loadedValue;
        } catch (Exception e) {
            throw new ValueRetrievalException(key, valueLoader, e);
        }
    }

    // 辅助方法：生成 Redis 的完整 Key (Prefix + key)
    private String getRedisKey(Object key) {
        return this.name + ":" + key.toString();
    }
}