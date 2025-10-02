package com.reservation.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

@Mapper
public interface RoomStockMapper {

    @Select("SELECT available_count FROM room_stock WHERE room_type_id = #{roomTypeId} AND stock_date = #{stockDate}")
    Integer getAvailableCount(@Param("roomTypeId") Long roomTypeId, @Param("stockDate") LocalDate stockDate);

    /**
     * 乐观锁扣减库存
     * @return 返回影响的行数，1代表成功，0代表失败
     */
    @Update("UPDATE room_stock SET available_count = available_count - 1 " +
            "WHERE room_type_id = #{roomTypeId} AND stock_date = #{stockDate} AND available_count > 0")
    int deductStock(@Param("roomTypeId") Long roomTypeId, @Param("stockDate") LocalDate stockDate);

    /**
     * 增加库存
     * @param roomTypeId
     * @param date
     * @param quantity
     */
    @Update("UPDATE room_stock SET available_count = available_count + #{quantity} " +
            "WHERE room_type_id = #{roomTypeId} AND stock_date = #{stockDate}")
    void releaseStock(@Param("roomTypeId")Integer roomTypeId, @Param("stockDate") LocalDate date,   @Param("quantity") int quantity);
}