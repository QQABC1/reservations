package com.reservation.dto.request;

import lombok.Data;

@Data
public class ActivityListRequest {
    // Default values match the API spec
    private int page = 1;
    private int pageSize = 10;

    // Optional status filter
    private String status;
}
