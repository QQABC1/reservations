package com.reservation.controller;

import com.reservation.entity.RoomType;
import com.reservation.service.HotelService;
import com.reservation.service.RoomTypesService;
import com.reservation.utils.Result;
import com.reservation.vo.RoomTypesVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
@RestController
@Slf4j
@RequestMapping("/api/room-types")
public class RoomTypesController {
    @Autowired
    private RoomTypesService roomTypesService;

    /**
     *
     * @param hotel_id
     * @return
     */
    @GetMapping("/{hotel_id}")
    public ResponseEntity<Result<List<RoomTypesVO>>> getRoomTypesByHotelId(@PathVariable Integer hotel_id) {
        log.info("查询房型的酒店id为{}", hotel_id);
        Result<List<RoomTypesVO>> result = roomTypesService.getRoomTypesByHotelId(hotel_id);
        return ResponseEntity.status(200).body(result);
    }

}
