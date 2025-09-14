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
     *  GET /api/hotels
     * @param keyword
     * @param page
     * @param perPage
     * @param city
     * @param sortBy
     * @param sortOrder
     * @return
     */
    @GetMapping
    public ResponseEntity<Result<HotelListVO>> getHotels(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer perPage,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder) {
        
//        log.info("查询酒店列表 - keyword:{}, page: {}, perPage: {}, city: {}, sortBy: {}, sortOrder: {}",
//                keyword,page, perPage, city, sortBy, sortOrder);
        
        Result<HotelListVO> result = hotelService.getHotelList(keyword,page, perPage, city, sortBy, sortOrder);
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