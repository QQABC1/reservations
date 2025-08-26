package com.reservation.vo;

import java.math.BigDecimal;
import java.util.List;

/**
 * 酒店列表卡片展示VO
 */
public class HotelCardVO {
    private Integer id;
    private String name;
    private String city;
    private String address;
    private BigDecimal rating;
    private BigDecimal priceCurrent;
    private BigDecimal originalPrice;
    private Integer roomsLeft;
    private String imageUrl;
    private List<String> tags;

    // 构造函数
    public HotelCardVO() {}

    // Getter和Setter方法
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

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public BigDecimal getPriceCurrent() {
        return priceCurrent;
    }

    public void setPriceCurrent(BigDecimal priceCurrent) {
        this.priceCurrent = priceCurrent;
    }

    public BigDecimal getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(BigDecimal originalPrice) {
        this.originalPrice = originalPrice;
    }

    public Integer getRoomsLeft() {
        return roomsLeft;
    }

    public void setRoomsLeft(Integer roomsLeft) {
        this.roomsLeft = roomsLeft;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }
}