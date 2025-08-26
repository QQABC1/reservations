package com.reservation.mapper;

import com.reservation.entity.Room;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RoomMapper {

    /**
     * 根据房型ID统计总房间数
     */
    long countByRoomTypeId(Integer roomTypeId);

    /**
     * 查找指定房型的可用房间
     */
    List<Room> findAvailableRoomsByRoomTypeId(@Param("roomTypeId") Integer roomTypeId);

    /**
     * 根据ID查找房间
     */
    Room findById(@Param("id") Integer id);

    /**
     * 更新房间状态
     */
    int updateRoomStatus(@Param("id") Integer id, @Param("status") Boolean status);

    /**
     * 分配房间给订单
     */
    int assignRoomToOrder(@Param("roomId") Integer roomId, @Param("orderId") Integer orderId);
}
