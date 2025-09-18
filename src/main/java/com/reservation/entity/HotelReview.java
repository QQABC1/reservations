package com.reservation.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class HotelReview {
    private Long id;
    private Long orderId;
    private Integer userId;
    private Long hotelId;
    private Integer rating;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}