package com.reservation.service;
public interface KnowledgeIndexingService {

    /**
     * 执行知识库的索引流程：
     * 1. 从数据库加载未处理的知识。
     * 2. 将知识切分为文本片段。
     * 3. 将文本片段向量化并存入向量存储。
     * 4. 更新数据库状态。
     */
    void indexKnowledge();
}