package com.reservation.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

// MyBatis配置类：告诉Spring去哪里找Mapper接口
@Configuration
@MapperScan("com.reservation.mapper") // 替换为你的Mapper接口所在包路径
public class MyBatisConfig {
    // 新手无需添加额外配置，此注解已足够
}
    