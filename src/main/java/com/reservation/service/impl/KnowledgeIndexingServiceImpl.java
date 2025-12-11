// 文件路径: src/main/java/com/reservation/service/impl/KnowledgeIndexingServiceImpl.java
package com.reservation.service.impl;

import com.reservation.service.KnowledgeIndexingService;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.loader.UrlDocumentLoader;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.net.URL;
import java.util.List;

@Service
@Slf4j
public class KnowledgeIndexingServiceImpl implements KnowledgeIndexingService {

    @Autowired
    private EmbeddingModel embeddingModel;

    @Autowired
    private EmbeddingStore<TextSegment> embeddingStore;

    private static final String KNOWLEDGE_BASE_DIR = "knowledge-base";

    @PostConstruct
    @Override
    public void indexKnowledge() {
        log.info("开始从文件系统加载并索引知识库 (手动实现 Ingest 逻辑)...");

        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath*:" + KNOWLEDGE_BASE_DIR + "/*.md");

            if (resources.length == 0) {
                log.warn("在 '{}' 目录下没有找到任何 .md 知识库文件。", KNOWLEDGE_BASE_DIR);
                return;
            }

            log.info("发现了 {} 个知识库文件，准备加载...", resources.length);

            DocumentParser parser = new TextDocumentParser();

            for (Resource resource : resources) {
                String fileName = resource.getFilename();
                if (fileName == null) continue;

                try {
                    URL resourceUrl = resource.getURL();
                    Document document = UrlDocumentLoader.load(resourceUrl, parser);

                    String hotelId = fileName.replace("hotel-", "").replace(".md", "");
                    document.metadata().put("hotel_id", hotelId);
                    document.metadata().put("source_file", fileName);

                    // --- 手动实现 Ingest 逻辑 ---

                    // 1. 切分 (Split)
                    // 将一个 Document 切分成多个 TextSegment (文本片段)
                    DocumentSplitter splitter = DocumentSplitters.recursive(800, 100);
                    List<TextSegment> segments = splitter.split(document);

                    // 2. 向量化 (Embed)
                    // 调用 EmbeddingModel 将所有文本片段批量转换为向量
                    List<Embedding> embeddings = embeddingModel.embedAll(segments).content();

                    // 3. 存储 (Store)
                    // 使用 EmbeddingStore 的 addAll 方法，将向量和对应的文本片段一起存入
                    embeddingStore.addAll(embeddings, segments);

                    log.info("成功索引文件: {}, 切分为 {} 个片段。", fileName, segments.size());

                } catch (Exception e) {
                    log.error("处理文件 '{}' 时发生错误: {}", fileName, e.getMessage(), e);
                }
            }

            log.info("知识库文件索引全部完成！");

        } catch (IOException e) {
            log.error("查找知识库文件时发生IO异常！", e);
        }
    }
}