package com.reservation.dto.request;

import lombok.Data;

@Data
public class ChatRequest {
    private String query;
    private String sessionId; // 可选，用于支持多轮对话
}