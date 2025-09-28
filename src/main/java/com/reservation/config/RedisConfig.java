package com.reservation.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

@Configuration
public class RedisConfig {
    // 您项目中应该已有 StringRedisTemplate 的配置，这里我们只增加 Lua 脚本的 Bean

//    @Bean
//    public RedisScript<Long> seckillScript() {
//        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
//        redisScript.setLocation(new ClassPathResource("lua/seckill.lua"));
//        redisScript.setResultType(Long.class);
//        return redisScript;
//    }
}