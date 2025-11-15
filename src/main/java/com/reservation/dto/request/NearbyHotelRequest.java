package com.reservation.dto.request;

import lombok.Data;

@Data
public class NearbyHotelRequest {
    private Double latitude;
    private Double longitude;
    private Double radius;
    private int page = 1;
    private int pageSize = 10;
    private String sortBy = "distance";
    private String sortOrder = "asc";
}
