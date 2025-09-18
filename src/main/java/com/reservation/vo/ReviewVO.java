package com.reservation.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ReviewVO {
    private Long reviewId;
    private Integer rating;
    private String content;
    private List<String> images;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") // 格式化日期时间
    private LocalDateTime createdAt;

    private ReviewUserVO user;
}