package com.reservation.service;

import com.reservation.dto.request.ChatRequest;

public interface ChatService {

    /**
     * 处理针对特定酒店的聊天请求。
     * @param hotelId   酒店ID
     * @param request   聊天请求体
     * @return AI生成的回答
     */
    String chatWithHotelAgent(Long hotelId, ChatRequest request);
}