package com.reservation.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class Room {

    private Integer id;

    private Integer roomTypeId; // 关联房型ID


    private String roomNumber;

    private Boolean status = true; // 1=可用，0=不可用


    private RoomType roomType;
}
    