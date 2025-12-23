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
     * 注意：由于 orders 表按 userId 分片，此查询会导致全路由（查询所有分片），属于正常现象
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
     * 修改点：ID 类型改为 Long
     * 这是一个高效查询，因为包含了分片键 userId
     */
    Order findByIdAndUserId(@Param("id") Long id, @Param("userId") Integer userId);

    /**
     * 更新订单状态
     * 修改点：ID 类型改为 Long
     */
    int updateOrderStatus(@Param("id") Long id, @Param("status") String status);

    /**
     * 根据用户ID和状态分页查询订单列表
     * 这是一个高效查询，因为包含了分片键 userId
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
     * 修改点：ID 类型改为 Long
     * 注意：如果没有 userId，ShardingSphere 可能会进行全路由扫描（除非配置了强制路由或提示）
     */
    Order findOrderById(@Param("orderId") Long orderId);
}