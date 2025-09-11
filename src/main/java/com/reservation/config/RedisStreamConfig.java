package com.reservation.config;

import com.reservation.consumer.SeckillMessageConsumer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.Subscription;

import javax.annotation.PostConstruct;
import java.time.Duration;

@Configuration
public class RedisStreamConfig {

    @Autowired
    private SeckillMessageConsumer seckillMessageConsumer;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    // Stream 和 Group 的名称
    private static final String STREAM_KEY = "seckill:orders:pending";
    private static final String GROUP_NAME = "seckill-group";

    // 在项目启动时尝试创建消费者组
    @PostConstruct
    private void initStreamGroup() {
        try {
            stringRedisTemplate.opsForStream().createGroup(STREAM_KEY, GROUP_NAME);
        } catch (Exception e) {
            // 如果组已存在，会抛出异常，这里可以捕获并记录日志
            System.out.println("Consumer group '" + GROUP_NAME + "' already exists or other error occurred.");
        }
    }

    @Bean
    public StreamMessageListenerContainer<String, MapRecord<String, String, String>> streamMessageListenerContainer(RedisConnectionFactory connectionFactory) {
        StreamMessageListenerContainer.StreamMessageListenerContainerOptions<String, MapRecord<String, String, String>> options =
                StreamMessageListenerContainer.StreamMessageListenerContainerOptions.builder()
                        .pollTimeout(Duration.ofSeconds(1))
                        .build();

        StreamMessageListenerContainer<String, MapRecord<String, String, String>> container =
                StreamMessageListenerContainer.create(connectionFactory, options);

        Subscription subscription = container.receive(
                Consumer.from(GROUP_NAME, "consumer-1"), // 消费者组和消费者名称
                StreamOffset.create(STREAM_KEY, ReadOffset.lastConsumed()),
                seckillMessageConsumer
        );

        container.start();
        return container;
    }
}