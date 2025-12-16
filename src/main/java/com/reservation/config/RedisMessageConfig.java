package com.reservation.config;

import com.reservation.config.cache.MultiLevelCache;
import com.reservation.dto.message.CacheMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;

@Configuration
public class RedisMessageConfig {

    private static final Logger log = LoggerFactory.getLogger(RedisMessageConfig.class);

    /**
     * 配置 Redis 消息监听容器
     */
    @Bean
    RedisMessageListenerContainer container(RedisConnectionFactory connectionFactory,
                                            MessageListenerAdapter listenerAdapter) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        // 订阅所有缓存通知的 Topic
        container.addMessageListener(listenerAdapter, new PatternTopic(MultiLevelCache.CACHE_PUBLISH_TOPIC));
        return container;
    }

    /**
     * 消息监听适配器，绑定具体的消息处理逻辑
     */
    @Bean
    MessageListenerAdapter listenerAdapter(CacheManager cacheManager, RedisTemplate<String, Object> redisTemplate) {
        return new MessageListenerAdapter(new MessageListener() {
            @Override
            public void onMessage(Message message, byte[] pattern) {
                try {
                    // 反序列化消息
                    CacheMessage cacheMessage = (CacheMessage) redisTemplate.getValueSerializer().deserialize(message.getBody());

                    if (cacheMessage == null) return;

                    // 关键：防止自己处理自己发出的消息（虽然删两次也没事，但这体现了细节）
                    if (MultiLevelCache.INSTANCE_ID.equals(cacheMessage.getSenderId())) {
                        return;
                    }

                    // 根据 cacheName 找到对应的 Cache 实例
                    Cache cache = cacheManager.getCache(cacheMessage.getCacheName());
                    if (cache instanceof MultiLevelCache) {
                        // 调用我们新增的 clearLocal 方法
                        ((MultiLevelCache) cache).clearLocal(cacheMessage.getKey());
                    }

                } catch (Exception e) {
                    log.error("处理缓存广播消息失败", e);
                }
            }
        });
    }
}