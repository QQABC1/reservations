package com.reservation.controller;

import com.reservation.dto.request.ActivityListRequest;
import com.reservation.service.SeckillService;
import com.reservation.utils.Result;
import com.reservation.vo.ActivityListVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    @Autowired
    private SeckillService seckillService;

    /**
     * 获取秒杀活动列表
     * @param request 包含分页和筛选参数
     * @return 分页的活动列表
     */
    @GetMapping("/activities")
    public Result<ActivityListVO> getActivities(ActivityListRequest request) {
        ActivityListVO data = seckillService.getActivities(request);
        return Result.success("查询成功", data);
    }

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