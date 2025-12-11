
package com.reservation.service.impl;

import com.reservation.dto.request.ChatRequest;
import com.reservation.entity.Hotel;
import com.reservation.mapper.HotelMapper;
import com.reservation.service.ChatService;
import com.reservation.service.HotelChatAgent;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Service
public class ChatServiceImpl implements ChatService {

    // 注入由 Spring 自动创建的核心组件
    @Autowired
    private ChatLanguageModel chatLanguageModel;

    @Autowired
    private EmbeddingModel embeddingModel;

    @Autowired
    private EmbeddingStore<TextSegment> embeddingStore;

    @Autowired
    private HotelMapper hotelMapper; // 用于根据ID查询酒店名称

    // 使用一个Map来缓存为每个酒店创建的Agent，避免重复构建
    private final Map<Long, HotelChatAgent> agentCache = new ConcurrentHashMap<>();

    @Override
    public String chatWithHotelAgent(Long hotelId, ChatRequest request) {
        // 1. 获取或创建该酒店专属的 Chat Agent
        HotelChatAgent agent = agentCache.computeIfAbsent(hotelId, this::createAgentForHotel);

        // 2. 获取酒店名称，用于注入到Prompt
        // 在真实项目中，这里应该处理酒店不存在的情况
        String hotelName = Optional.ofNullable(hotelMapper.findById(hotelId.intValue()))
                .map(Hotel::getName)
                .orElse("本酒店");

        // 3. 执行聊天
        // sessionID 保证了每个用户的对话历史是独立的
        String sessionId = request.getSessionId() != null ? request.getSessionId() : "default-session";
        return agent.chat(sessionId, hotelName, request.getQuery());
    }

    /**
     * 为指定的酒店ID创建一个新的 HotelChatAgent 实例。
     * @param hotelId 酒店ID
     * @return 配置好的 HotelChatAgent
     */
    private HotelChatAgent createAgentForHotel(Long hotelId) {
        // a. 创建一个内容检索器 (ContentRetriever)
        // 这个检索器会自动从我们全局的 embeddingStore 中查找内容
        ContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(3) // 每次检索返回最相关的3个知识片段
                .minScore(0.6) // 设置一个相关性得分阈值
                // 关键：设置元数据过滤器，确保只检索这个酒店的知识！
                .filter(obj -> {
                    // 1. 接受编译器认为的 Object 类型参数
                    if (obj instanceof dev.langchain4j.data.document.Metadata) {
                        // 2. 在 lambda 内部，进行强制类型转换
                        dev.langchain4j.data.document.Metadata metadata = (dev.langchain4j.data.document.Metadata) obj;

                        // 3. 后续逻辑与之前相同，但现在是在类型明确的 metadata 对象上操作
                        Map<String, String> metadataMap = metadata.asMap();
                        String hotelIdValue = metadataMap.get("hotel_id");

                        return hotelIdValue != null && hotelIdValue.equals(hotelId.toString());
                    }
                    // 如果传入的对象不是 Metadata 类型，则不匹配
                    return false;
                })
                // ================================================
                .build();


        // b. 创建一个对话记忆 (ChatMemory)，用于支持多轮对话
        // MessageWindowChatMemory 会保留最近的10条消息
        ChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(10);

        // c. 使用 AiServices "编译" 我们的接口，将所有组件连接起来
        return AiServices.builder(HotelChatAgent.class)
                .chatLanguageModel(chatLanguageModel)
                .contentRetriever(contentRetriever) // 注入我们定制的检索器
                .chatMemoryProvider(sessionId -> chatMemory) // 提供对话记忆
                .build();
    }
}