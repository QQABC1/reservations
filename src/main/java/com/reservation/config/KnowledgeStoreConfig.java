package com.reservation.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KnowledgeStoreConfig {

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        // 保持不变，我们仍然使用内存向量存储
        return new InMemoryEmbeddingStore<>();
    }
}