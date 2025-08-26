package com.reservation.vo;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class OrderVO {
    private Integer id;
    private String hotelName;
    private String roomName;
    private String hotelImageUrl;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dateFrom;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dateTo;
    private BigDecimal amount;
    private String status;

    // Getters and Setters
}