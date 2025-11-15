package com.reservation.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class HotelCardWithDistanceVO {
    private Integer id;
    private String name;
    private String address;
    private BigDecimal rating;
    private BigDecimal priceCurrent;
    private String imageUrl;
    private List<String> tags;
    private Double distanceKm;
}
