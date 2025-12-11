// 文件路径: src/main/java/com/reservation/config/AiModelConfig.java
package com.reservation.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.dashscope.QwenChatModel;
import dev.langchain4j.model.dashscope.QwenEmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// 修正：由于构建器中没有timeout方法，移除对 java.time.Duration 的导入
// import java.time.Duration;

@Configuration
public class AiModelConfig {

    // 从 application.yml 文件中读取 API Key
    @Value("${ai.llm.dashscope.api-key}")
    private String apiKey;

    /**
     * 创建并配置通义千问的 ChatLanguageModel Bean.
     * @return ChatLanguageModel 实例
     */
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return QwenChatModel.builder()
                .apiKey(apiKey)
                // 使用 qwen-max 模型，适合复杂的问答和对话
                .modelName("qwen-max")
                // 关键修正：移除不存在的 .timeout() 方法调用
                // .timeout(Duration.ofSeconds(60))
                // temperature 属性是存在的，可以保留
                .temperature(0.7f) // 注意：源码中 temperature 是 Float 类型，使用 0.7f 更严谨
                .build();
    }

    /**
     * 创建并配置通义千问的 EmbeddingModel Bean.
     * @return EmbeddingModel 实例
     */
    @Bean
    public EmbeddingModel embeddingModel() {
        return QwenEmbeddingModel.builder()
                .apiKey(apiKey)
                // 使用 text-embedding-v2 模型
                .modelName("text-embedding-v2")
                // 关键修正：移除不存在的 .timeout() 方法调用
                // .timeout(Duration.ofSeconds(60))
                .build();
    }
}