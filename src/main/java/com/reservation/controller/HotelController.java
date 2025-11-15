package com.reservation.controller;

import com.reservation.dto.request.AvailableHotelSearchRequest;
import com.reservation.dto.request.NearbyHotelRequest;
import com.reservation.entity.Hotel;
import com.reservation.service.HotelService;
import com.reservation.utils.Result;
import com.reservation.vo.HotelListVO;
import com.reservation.vo.HotelDetailVO;
import com.reservation.vo.NearbyHotelListVO;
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

        Result<HotelListVO> result = hotelService.getHotelList(keyword, page, perPage, city, sortBy, sortOrder);
        return ResponseEntity.ok(result);
    }

    /**
     * 根据酒店id查询详细页面
     *
     * @param hotel_id
     * @return
     */
    @GetMapping("/{hotel_id}")
    public ResponseEntity<Result<HotelDetailVO>> getHotel(@PathVariable Integer hotel_id) {
        log.info("查询酒店详情id:{}", hotel_id);
        Result<HotelDetailVO> result = hotelService.getHotel(hotel_id);
        return ResponseEntity.status(200).body(result);
    }

    /**
     * 新增接口：按日期范围搜索可预订的酒店列表
     * GET /api/hotels/available
     */
    @GetMapping("/available")
    public ResponseEntity<Result<HotelListVO>> getAvailableHotels(
            AvailableHotelSearchRequest request) { // 直接使用DTO接收所有参数

        log.info("按日期搜索可用酒店 - 请求参数: {}", request);

        // 参数校验
        if (request.getDateFrom() == null || request.getDateTo() == null) {
            return ResponseEntity.badRequest().body(Result.error("入住和离店日期不能为空"));
        }
        if (!request.getDateTo().isAfter(request.getDateFrom())) {
            return ResponseEntity.badRequest().body(Result.error("离店日期必须晚于入住日期"));
        }

        Result<HotelListVO> result = hotelService.getAvailableHotelList(request);
        return ResponseEntity.ok(result);

    }

    @GetMapping("/nearby")
    public ResponseEntity<Result<NearbyHotelListVO>> getNearbyHotels(NearbyHotelRequest request) {
        if (request.getLatitude() == null || request.getLongitude() == null || request.getRadius() == null) {
            return ResponseEntity.badRequest().body(Result.error("请求参数无效，latitude, longitude 和 radius 不能为空", 400));
        }
        NearbyHotelListVO data = hotelService.getNearbyHotels(request);
        return ResponseEntity.ok(Result.success("查询成功", data));
    }
}
