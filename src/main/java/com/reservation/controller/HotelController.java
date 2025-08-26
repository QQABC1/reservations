package com.reservation.controller;

import com.reservation.entity.Hotel;
import com.reservation.service.HotelService;
import com.reservation.utils.Result;
import com.reservation.vo.HotelListVO;
import com.reservation.vo.HotelDetailVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 酒店控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/hotels")
public class HotelController {
    
    @Autowired
    private HotelService hotelService;
    
    /**
     * 获取酒店列表
     * GET /api/hotels
     * 
     * @param page 页码，默认1
     * @param perPage 每页数量，默认10
     * @param city 城市筛选，可选
     * @param sortBy 排序字段，可选（price, rating）
     * @param sortOrder 排序方向，可选（asc, desc），默认desc
     * @return 酒店列表响应
     */
    @GetMapping
    public ResponseEntity<Result<HotelListVO>> getHotels(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer perPage,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder) {
        
        log.info("查询酒店列表 - page: {}, perPage: {}, city: {}, sortBy: {}, sortOrder: {}", 
                page, perPage, city, sortBy, sortOrder);
        
        Result<HotelListVO> result = hotelService.getHotelList(page, perPage, city, sortBy, sortOrder);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据酒店id查询详细页面
     * @param hotel_id
     * @return
     */
    @GetMapping("/{hotel_id}")
    public ResponseEntity<Result<HotelDetailVO>> getHotel(@PathVariable Integer hotel_id) {
        log.info("查询酒店详情id:{}", hotel_id);
        Result<HotelDetailVO> result = hotelService.getHotel(hotel_id);
        return ResponseEntity.status(200).body(result);
    }
}