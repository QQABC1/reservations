package com.reservation.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reservation.dto.request.HotelUpdateRequest;
import com.reservation.service.HotelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminHotelControllerTest {

    private MockMvc mockMvc;

    @Mock
    private HotelService hotelService;

    @InjectMocks
    private AdminHotelController adminHotelController;

    // 用于将 Java 对象转为 JSON 字符串
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        // standaloneSetup: 只测试这一个 Controller，无需加载 Spring 上下文
        // 这是最快的 Controller 测试方式
        mockMvc = MockMvcBuilders.standaloneSetup(adminHotelController).build();
    }

    @Test
    void testUpdateHotel_Success() throws Exception {
        // Given
        Integer hotelId = 1; // 假设用的是 Integer ID
        HotelUpdateRequest request = new HotelUpdateRequest();
        request.setName("New Hotel Name");
        request.setDescription("Updated Description");

        // When & Then
        mockMvc.perform(put("/api/admin/hotels/{id}", hotelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))) // 模拟发送 JSON Body
                .andExpect(status().isOk()) // 期望 HTTP 200
                .andExpect(jsonPath("$.code").value(200)) // 假设 Result.success 默认 code 是 200 (如果是0请改为0)
                .andExpect(jsonPath("$.message").value("更新成功，缓存已同步清理")); // 验证返回消息

        // 验证 Service 层是否被正确调用 (verify 是 Mockito 的灵魂)
        verify(hotelService).updateHotel(eq(hotelId), any(HotelUpdateRequest.class));
    }

    @Test
    void testUpdateHotel_InvalidId() throws Exception {
        // 测试非法参数场景
        mockMvc.perform(put("/api/admin/hotels/{id}", -1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk()) // 即使业务错误，通常 HTTP 状态码也是 200
                .andExpect(jsonPath("$.code").value(500)) // 假设 Result.error 默认 code 是 500
                .andExpect(jsonPath("$.message").value("酒店ID不合法"));
    }
}