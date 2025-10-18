package com.reservation.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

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
    /**
     * 查找在指定日期范围内，每一天都有可用库存的房型ID
     * @param dateFrom 入住日期
     * @param dateTo 离店日期 (SQL查询时不包含此日期)
     * @param totalDays 总天数
     * @return 可用的房型ID列表
     */
    List<Long> findAvailableRoomTypeIds(@Param("dateFrom") LocalDate dateFrom,  @Param("dateTo") LocalDate dateTo, @Param("totalDays") long totalDays);
}