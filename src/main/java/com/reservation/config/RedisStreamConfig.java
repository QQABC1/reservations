package com.reservation.config;

import com.reservation.consumer.OrderCreationConsumer;
import com.reservation.consumer.SeckillMessageConsumer;
import com.reservation.consumer.StockReleaseConsumer;
import lombok.extern.slf4j.Slf4j;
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

import javax.annotation.PostConstruct;
import java.time.Duration;

/**
 * Redis Stream 消息队列的统一配置类
 * 负责创建和管理所有的消息监听器
 */
@Slf4j
@Configuration
public class RedisStreamConfig {

    // 1. 注入所有需要处理消息的消费者 Bean
    @Autowired
    private SeckillMessageConsumer seckillMessageConsumer;
    @Autowired
    private OrderCreationConsumer orderCreationConsumer;
    @Autowired
    private StockReleaseConsumer stockReleaseConsumer;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    // 2. 将所有 Stream 和 Group 的名称定义为常量，方便管理
    // 秒杀业务相关
    private static final String SECKILL_STREAM_KEY = "seckill:orders:pending";
    private static final String SECKILL_GROUP_NAME = "seckill-group";
    // 订单创建业务相关
    private static final String ORDER_CREATE_STREAM_KEY = "order:create:success";
    private static final String ORDER_CREATE_GROUP_NAME = "order-create-group";
    // 订单取消与库存释放业务相关
    private static final String ORDER_CANCELLED_STREAM_KEY = "order:cancelled";
    private static final String STOCK_RELEASE_GROUP_NAME = "stock-release-group";

    /**
     * 这是一个很好的实践：在项目启动时，就尝试创建所有需要的消费者组。
     * 这样可以确保程序在任何时候启动，监听器都能正常工作。
     */
    @PostConstruct
    private void initStreamGroups() {
        log.info("开始初始化 Redis Stream 消费者组...");
        createGroupIfNotExists(SECKILL_STREAM_KEY, SECKILL_GROUP_NAME);
        createGroupIfNotExists(ORDER_CREATE_STREAM_KEY, ORDER_CREATE_GROUP_NAME);
        createGroupIfNotExists(ORDER_CANCELLED_STREAM_KEY, STOCK_RELEASE_GROUP_NAME);
        log.info("Redis Stream 消费者组初始化完成。");
    }

    /**
     * 这是一个辅助方法，用来创建消费者组，如果组已存在，则会捕获异常并打印提示。
     */
    private void createGroupIfNotExists(String streamKey, String groupName) {
        try {
            stringRedisTemplate.opsForStream().createGroup(streamKey, groupName);
            log.info("成功创建消费者组 -> [Stream: {}, Group: {}]", streamKey, groupName);
        } catch (Exception e) {
            log.warn("消费者组已存在，无需创建 -> [Stream: {}, Group: {}]", streamKey, groupName);
        }
    }

    /**
     * 创建一个统一的 StreamMessageListenerContainer Bean
     * 这一个容器将管理项目中所有的 Stream 消息监听
     */
    @Bean
    public StreamMessageListenerContainer<String, MapRecord<String, String, String>> streamMessageListenerContainer(RedisConnectionFactory connectionFactory) {

        // 3. 创建监听器容器的配置选项 (Options)
        StreamMessageListenerContainer.StreamMessageListenerContainerOptions<String, MapRecord<String, String, String>> options =
                StreamMessageListenerContainer.StreamMessageListenerContainerOptions.builder()
                        // 拉取消息的超时时间，即如果没有新消息，阻塞等待1秒
                        .pollTimeout(Duration.ofSeconds(1))
                        .build();

        // 4. 根据配置创建监听器容器 (Container)
        StreamMessageListenerContainer<String, MapRecord<String, String, String>> container =
                StreamMessageListenerContainer.create(connectionFactory, options);

        // 5. 为这个容器注册多个监听订阅 (Subscription)

        // 订阅【秒杀成功】消息
        container.receive(
                Consumer.from(SECKILL_GROUP_NAME, "seckill-consumer-1"),
                StreamOffset.create(SECKILL_STREAM_KEY, ReadOffset.lastConsumed()),
                seckillMessageConsumer
        );

        // 订阅【订单创建成功】消息
        container.receive(
                Consumer.from(ORDER_CREATE_GROUP_NAME, "order-creation-consumer-1"),
                StreamOffset.create(ORDER_CREATE_STREAM_KEY, ReadOffset.lastConsumed()),
                orderCreationConsumer
        );

        // 订阅【订单已取消】消息
        container.receive(
                Consumer.from(STOCK_RELEASE_GROUP_NAME, "stock-release-consumer-1"),
                StreamOffset.create(ORDER_CANCELLED_STREAM_KEY, ReadOffset.lastConsumed()),
                stockReleaseConsumer
        );

        // 6. 启动容器，开始监听
        container.start();

        if (container.isRunning()) {
            log.info("容器正在运行，已订阅消息");
        } else {
            log.info("容器未运行，未订阅消息");
        }
        return container;
    }
}