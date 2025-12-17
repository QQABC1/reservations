package com.reservation.config.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.reservation.dto.message.CacheMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MultiLevelCacheTest {

    private MultiLevelCache multiLevelCache;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;
    @Mock
    private Cache<Object, Object> caffeineCache;

    private final String CACHE_NAME = "hotel";
    private final long EXPIRATION = 3600L;

    @BeforeEach
    void setUp() {
        // 关键修改 1：使用 lenient() 避免 UnnecessaryStubbingException
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        multiLevelCache = new MultiLevelCache(CACHE_NAME, redisTemplate, caffeineCache, EXPIRATION);
    }

    @Test
    @DisplayName("查询：L1(Caffeine) 命中 -> 直接返回，不查 Redis")
    void testLookup_L1Hit() {
        String key = "101";
        String expectedValue = "Local-Cache-Data";

        when(caffeineCache.getIfPresent(key)).thenReturn(expectedValue);

        Object result = multiLevelCache.lookup(key);

        assertEquals(expectedValue, result);
        verify(redisTemplate, never()).opsForValue();
    }

    @Test
    @DisplayName("查询：L1 未命中，L2(Redis) 命中 -> 返回数据并【自动回填】L1")
    void testLookup_L1Miss_L2Hit_Backfill() {
        String key = "101";
        String redisKey = CACHE_NAME + ":" + key;
        String expectedValue = "Redis-Remote-Data";

        when(caffeineCache.getIfPresent(key)).thenReturn(null);
        when(valueOperations.get(redisKey)).thenReturn(expectedValue);

        Object result = multiLevelCache.lookup(key);

        assertEquals(expectedValue, result);
        verify(caffeineCache).put(key, expectedValue);
    }

    @Test
    @DisplayName("写入：应双写 (Redis + Caffeine)")
    void testPut() {
        String key = "101";
        String value = "New-Data";
        String redisKey = CACHE_NAME + ":" + key;

        multiLevelCache.put(key, value);

        verify(valueOperations).set(eq(redisKey), eq(value), eq(EXPIRATION), eq(TimeUnit.SECONDS));
        verify(caffeineCache).put(key, value);
    }

    @Test
    @DisplayName("写入：写入 null 值")
    void testPut_NullValue() {
        String key = "999";
        String redisKey = CACHE_NAME + ":" + key;

        multiLevelCache.put(key, null);

        // 关键修改 2：根据实际情况，验证写入的是 null 还是包装对象
        // 如果您的 put 方法实现是直接传 null，就用 isNull()
        verify(valueOperations).set(eq(redisKey), isNull(), eq(EXPIRATION), eq(TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("驱逐：应双删 (Redis + Local) 并发送广播消息")
    void testEvict_BroadCast() {
        String key = "101";
        String redisKey = CACHE_NAME + ":" + key;

        multiLevelCache.evict(key);

        verify(redisTemplate).delete(redisKey);
        verify(caffeineCache).invalidate(key);

        ArgumentCaptor<String> topicCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object> messageCaptor = ArgumentCaptor.forClass(Object.class);

        verify(redisTemplate).convertAndSend(topicCaptor.capture(), messageCaptor.capture());

        assertEquals(MultiLevelCache.CACHE_PUBLISH_TOPIC, topicCaptor.getValue());
        assertTrue(messageCaptor.getValue() instanceof CacheMessage);
    }
}