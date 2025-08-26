package com.reservation.mapper;

import com.reservation.entity.Order;
import com.reservation.vo.OrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface OrderMapper {

    /**
     * 统计指定房型在日期范围内的已预订数量
     */
    Integer countBookedRooms(@Param("roomTypeId") Integer roomTypeId,
                          @Param("dateFrom") LocalDate dateFrom,
                          @Param("dateTo") LocalDate dateTo);

    /**
     * 插入订单
     */
    void insert(Order order);

    /**
     * 根据ID和用户ID查找订单
     */
    Order findByIdAndUserId(@Param("id") Integer id, @Param("userId") Integer userId);

    /**
     * 更新订单状态
     */
    int updateOrderStatus(@Param("id") Integer id, @Param("status") String status);

    /**
     * 根据用户ID和状态分页查询订单列表
     */
    List<OrderVO> findOrdersByUserIdAndStatus(@Param("userId") Integer userId,
                                              @Param("status") String status,
                                              @Param("offset") int offset,
                                              @Param("limit") int limit);

    /**
     * 根据用户ID和状态统计订单总数
     */
    long countOrdersByUserIdAndStatus(@Param("userId") Integer userId, @Param("status") String status);

    /**
     * 根据ID查询订单
     */
    Order findOrderById(@Param("orderId") Integer orderId);


}
