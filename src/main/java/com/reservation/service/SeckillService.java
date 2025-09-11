package com.reservation.service;

public interface SeckillService {
    /**
     * 执行抢购优惠券操作
     * @param activityId 活动ID
     */
    void grabCoupon(Long activityId);
}