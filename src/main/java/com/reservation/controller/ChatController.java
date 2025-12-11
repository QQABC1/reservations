
package com.reservation.controller;

import com.reservation.dto.request.ChatRequest;
import com.reservation.dto.response.ChatResponse;
import com.reservation.service.ChatService;
import com.reservation.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    /**
     * 与指定酒店的智能客服进行聊天
     * @param hotelId 酒店ID，从URL路径中获取
     * @param request 聊天请求，包含问题和会话ID
     * @return AI生成的回答
     */
    @PostMapping("/{hotelId}")
    public Result<ChatResponse> chatWithHotel(
            @PathVariable Long hotelId,
            @RequestBody ChatRequest request) {

        if (request.getQuery() == null || request.getQuery().trim().isEmpty()) {
            return Result.error("问题内容不能为空",400);
        }

        try {
            String answer = chatService.chatWithHotelAgent(hotelId, request);
            return Result.success("回复成功", new ChatResponse(answer));
        } catch (Exception e) {
            // 记录详细的异常日志
            // log.error("聊天服务异常, hotelId: {}, query: {}", hotelId, request.getQuery(), e);
            return Result.error("抱歉，客服机器人暂时无法响应，请稍后再试。",500);
        }
    }
}