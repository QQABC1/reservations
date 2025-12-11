
package com.reservation.service;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface HotelChatAgent {

    /**
     * 定义一个聊天方法。
     *
     * @param sessionId      每个用户的会话ID，用于隔离不同用户的对话历史。
     * @param hotelName      酒店名称，将通过 @V("hotelName") 注入到 SystemMessage 中。
     * @param userMessage    用户的提问，会被自动识别并包装。
     * @return AI生成的回答。
     */
    @SystemMessage({
            "你现在是 '{{hotelName}}' 酒店的一名专业、热情、友好的客服助理。",
            "请根据我提供的“相关资料”，用礼貌和专业的语气回答用户的问题。",
            "在回答的开头，请称呼用户为“您好”。",
            "如果相关资料中没有提到与问题相关的信息，就回答：“非常抱歉，关于这个问题我暂时无法提供准确信息。为了给您最精确的答复，建议您直接拨打酒店前台电话进行咨询。”",
            "请不要编造资料中不存在的信息。"
    })
    String chat(@MemoryId String sessionId, @V("hotelName") String hotelName, @UserMessage String userMessage);
}