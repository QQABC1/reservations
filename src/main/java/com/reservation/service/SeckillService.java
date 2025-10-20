package com.reservation.service;
import com.reservation.dto.request.ActivityListRequest;
import com.reservation.vo.ActivityListVO;



public interface SeckillService {
    /**
     * 执行抢购优惠券操作
     * @param activityId 活动ID
     */
    void grabCoupon(Long activityId);

    /**
     * 获取秒杀活动列表
     * @param request 请求参数
     * @return 活动列表视图对象
     */
    ActivityListVO getActivities(ActivityListRequest request);
}