package com.reservation.controller;

import com.reservation.service.SeckillService;
import com.reservation.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    @Autowired
    private SeckillService seckillService;

    /**
     * 抢购优惠券
     * @param activityId
     * @return
     */
    @PostMapping("/grab/{activityId}")
    public Result<String> grab(@PathVariable("activityId") Long activityId) {
        // 假设JwtTokenUserInterceptor已经将用户ID存入BaseContext
        seckillService.grabCoupon(activityId);
        return Result.success("抢购成功，请稍后在“我的优惠券”中查看！");
    }
}