package com.reservation.dto.request;

import lombok.Data;

@Data
public class HotelUpdateRequest {
    /**
     * 酒店名称
     */
    private String name;

    /**
     * 酒店地址
     */
    private String address;

    /**
     * 酒店亮点描述 (逗号分隔)
     */
    private String description;

    /**
     * 酒店图片URL (可选更新)
     */
    private String imageUrl;
}