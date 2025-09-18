package com.reservation.dto.request;

import lombok.Data;
import java.util.List;

@Data
public class ReviewSubmitRequest {

    private Integer rating;
    private String content;
    private List<String> imageUrls;
}