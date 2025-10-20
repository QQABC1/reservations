package com.reservation.dto.request;

import lombok.Data;

@Data
public class UserCouponListRequest {
    private int page = 1;
    private int pageSize = 10;
    private String status; // UNUSED, USED, EXPIRED
}