package com.reservation.dto.request;

import lombok.Data;
import java.time.LocalDate;

@Data
public class OrderSubmitRequest {
    private Integer hotelId;
    private Integer roomTypeId;
    private String userName;
    private String userPhone;
    private LocalDate dateFrom;
    private LocalDate dateTo;
}