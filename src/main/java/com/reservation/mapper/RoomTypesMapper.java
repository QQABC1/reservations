package com.reservation.mapper;

import com.reservation.entity.RoomType;
import com.reservation.entity.User;
import com.reservation.vo.RoomTypesVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 房间类型数据访问层接口
 */
@Mapper
public interface RoomTypesMapper {

    /**
     * 根据酒店id查询房间类型
     * @param hotelId
     * @return
     */
    List<RoomType> getRoomTypesByHotelId(Integer hotelId);

    /**
     * 根据房型ID查询价格
     */
    BigDecimal selectPriceById(Integer roomTypeId);

    /**
     * 根据房型ID查询名称
     */
    String selectNameById(Integer roomTypeId);

    /**
     * 根据房型ID列表，查询不重复的酒店ID列表
     */
    List<Long> findHotelIdsByRoomTypeIds(@Param("roomTypeIds") List<Long> roomTypeIds);
}
