package com.reservation.service;

import com.reservation.entity.RoomType;
import com.reservation.utils.Result;
import com.reservation.vo.RoomTypesVO;

import java.util.List;

public interface RoomTypesService {
    /**
     * 根据酒店id查询房间类型
     * @param hotelId
     * @return
     */
    Result<List<RoomTypesVO>> getRoomTypesByHotelId(Integer hotelId);

}
