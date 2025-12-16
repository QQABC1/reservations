package com.reservation.controller;

import com.reservation.dto.request.HotelUpdateRequest;
import com.reservation.service.HotelService;
import com.reservation.utils.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/hotels")
public class AdminHotelController {

    @Autowired
    private HotelService hotelService;

    /**
     * 更新酒店信息接口
     * PUT /api/admin/hotels/{id}
     */
    @PutMapping("/{id}")
    public Result<String> updateHotel(@PathVariable Integer id, @RequestBody HotelUpdateRequest request) {
        // 简单参数校验
        if (id == null || id <= 0) {
            return Result.error("酒店ID不合法");
        }

        hotelService.updateHotel(id, request);
        return Result.success("更新成功，缓存已同步清理");
    }
}