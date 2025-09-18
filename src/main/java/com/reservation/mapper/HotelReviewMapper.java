package com.reservation.mapper;

import com.reservation.entity.HotelReview;
import com.reservation.vo.ReviewVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HotelReviewMapper {

    /**
     * 根据订单ID查询评价是否存在，用于重复性校验
     * @param orderId
     * @return
     */
    @Select("SELECT COUNT(*) FROM hotel_review WHERE order_id = #{orderId}")
    int countByOrderId(Long orderId);

    /**
     * 插入一条新的评价
     * @param hotelReview
     */
    @Insert("INSERT INTO hotel_review (order_id, user_id, hotel_id, rating, content, created_at, updated_at) " +
            "VALUES (#{orderId}, #{userId}, #{hotelId}, #{rating}, #{content}, NOW(), NOW())")
    // @Options 注解可以让 MyBatis 将自增的主键ID回填到传入的 hotelReview 对象的 id 属性中
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(HotelReview hotelReview);


    /**
     * 根据酒店ID统计评价总数
     * @param hotelId
     * @return
     */
    @Select("SELECT COUNT(*) FROM hotel_review WHERE hotel_id = #{hotelId}")
    Long countByHotelId(Long hotelId);

    /**
     * 分页查询酒店的评价列表（包含用户信息）
     * 使用 LEFT JOIN 一次性查出评价和对应的用户信息
     * @param hotelId
     * @param offset
     * @param pageSize
     * @return
     */
    List<ReviewVO> findReviewsWithUserByHotelId(@Param("hotelId") Integer hotelId, @Param("offset") Integer offset, @Param("pageSize") Integer pageSize);
}