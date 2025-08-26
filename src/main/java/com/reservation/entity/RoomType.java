package com.reservation.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class RoomType {

    private Integer id;
    private Integer hotelId; // 关联酒店ID
    private String name;
    private String description;
    private BigDecimal price;
    private String imageUrl;

    private Boolean active = true;

    private Hotel hotel;
}
    