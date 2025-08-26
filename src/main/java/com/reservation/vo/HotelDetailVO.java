package com.reservation.vo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 酒店详情VO
 */
public class HotelDetailVO {
    private Integer id;
    private String name;
    private String address;
    private List<String> images;
    private List<String> highlights;
    private BigDecimal todayMinPrice;

    public HotelDetailVO() {
        this.images = new ArrayList<>();
        this.highlights = new ArrayList<>();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images;
    }

    public List<String> getHighlights() {
        return highlights;
    }

    public void setHighlights(List<String> highlights) {
        this.highlights = highlights;
    }

    public BigDecimal getTodayMinPrice() {
        return todayMinPrice;
    }

    public void setTodayMinPrice(BigDecimal todayMinPrice) {
        this.todayMinPrice = todayMinPrice;
    }
}
