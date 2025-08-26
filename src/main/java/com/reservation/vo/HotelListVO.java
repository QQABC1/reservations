package com.reservation.vo;

import java.util.List;

/**
 * 酒店列表响应VO
 */
public class HotelListVO {
    private PaginationVO pagination;
    private List<HotelCardVO> items;

    // 构造函数
    public HotelListVO() {}

    public HotelListVO(PaginationVO pagination, List<HotelCardVO> items) {
        this.pagination = pagination;
        this.items = items;
    }

    // Getter和Setter方法
    public PaginationVO getPagination() {
        return pagination;
    }

    public void setPagination(PaginationVO pagination) {
        this.pagination = pagination;
    }

    public List<HotelCardVO> getItems() {
        return items;
    }

    public void setItems(List<HotelCardVO> items) {
        this.items = items;
    }
}