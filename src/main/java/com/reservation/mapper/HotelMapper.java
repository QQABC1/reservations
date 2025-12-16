package com.reservation.mapper;

import com.reservation.entity.Hotel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.math.BigDecimal;

/**
 * 酒店数据访问层接口
 */
@Mapper
public interface HotelMapper {

    /**
     * 分页查询酒店列表
     * @param keyword 搜索关键词
     * @param offset 偏移量
     * @param limit 限制数量
     * @param city 城市（可选）
     * @param sortBy 排序字段
     * @param sortOrder 排序方向
     * @return 酒店列表
     */
    List<Hotel> findHotelsWithPagination(
            @Param("keyword")  String keyword,
            @Param("offset") Integer offset,
            @Param("limit") Integer limit,
            @Param("city") String city,
            @Param("sortBy") String sortBy,
            @Param("sortOrder") String sortOrder
    );
    
    /**
     * 查询酒店总数
     * @param city 城市（可选）
     * @return 总数
     */
    Long countHotels(@Param("city") String city);
    
    /**
     * 根据ID查询酒店
     * @param id 酒店ID
     * @return 酒店信息
     */
    Hotel findById(@Param("id") Integer id);

    /**
     * 查询指定酒店的房型最低价
     * @param hotelId 酒店ID
     * @return 最低价格
     */
    BigDecimal findMinRoomPriceByHotelId(@Param("hotelId") Integer hotelId);
    
    /**
     * 插入酒店
     * @param hotel 酒店信息
     * @return 影响行数
     */
    int insert(Hotel hotel);
    
    /**
     * 更新酒店信息
     * @param hotel 酒店信息
     * @return 影响行数
     */
    int update(Hotel hotel);

    /**
     * 在可用酒店ID范围内，结合其他条件进行分页查询
     */
    List<Hotel> findAvailableHotelsPaginated(@Param("hotelIds") List<Long> hotelIds,
                                             @Param("keyword") String keyword,
                                             @Param("city") String city,
                                             @Param("sortBy") String sortBy,
                                             @Param("sortOrder") String sortOrder,
                                             @Param("limit") int limit,
                                             @Param("offset") int offset);

    /**
     * 在可用酒店ID范围内，结合其他条件计算总数
     */
    long countAvailableHotels(@Param("hotelIds") List<Long> hotelIds,
                              @Param("keyword") String keyword,
                              @Param("city") String city);

    List<Hotel> findAllWithLocation();

    List<Hotel> findHotelsByIds(@Param("ids") List<Integer> ids);

    void updateById(Hotel hotel);
}
