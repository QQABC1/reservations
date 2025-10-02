package com.reservation.entity;

import lombok.Data;
import java.time.LocalDate;

@Data
public class RoomStock {
    private Long id;
    private Long roomTypeId;
    private LocalDate stockDate; // 库存日期
    private Integer totalCount;  // 当天总房量
    private Integer availableCount; // 当天可用房量
}