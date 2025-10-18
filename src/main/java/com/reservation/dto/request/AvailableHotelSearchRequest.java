package com.reservation.dto.request;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class AvailableHotelSearchRequest {

    // 关键参数：入住和离店日期
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFrom; // 必需

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateTo;   // 必需

    // 其他可选的筛选参数，与原有接口保持一致
    private String keyword;
    private String city;
    private String sortBy;
    private String sortOrder = "desc";

    // 分页参数
    private int page = 1;
    private int perPage = 10;
}