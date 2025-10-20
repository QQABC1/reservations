package com.reservation.mapper;

import com.reservation.entity.CouponTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CouponTemplateMapper {
    /**
     * 查询在指定时间范围内即将开始且尚未预热的秒杀活动
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 活动列表
     */
    @Select("SELECT * FROM coupon_template " +
            "WHERE seckill_start_time BETWEEN #{startTime} AND #{endTime} " +
            "AND preheat_status = 0")
    List<CouponTemplate> findUpcomingAndNotPreheated(@Param("startTime") LocalDateTime startTime,
                                                     @Param("endTime") LocalDateTime endTime);

    /**
     * 根据ID更新活动的预热状态
     * @param id 活动ID
     * @param status 目标状态
     */
    @Update("UPDATE coupon_template SET preheat_status = #{status} WHERE id = #{id}")
    void updatePreheatStatusById(@Param("id") Long id, @Param("status") int status);

    /**
     * 查询在指定时间点之前已结束，且尚未被清理的活动
     * @param cleanupTime 清理时间点，早于此时间的活动将被查询
     * @return 活动列表
     */
    @Select("SELECT * FROM coupon_template " +
            "WHERE seckill_end_time < #{cleanupTime} " +
            "AND cleanup_status = 0")
    List<CouponTemplate> findEndedAndNotCleanedUp(@Param("cleanupTime") LocalDateTime cleanupTime);

    /**
     * 根据ID更新活动的清理状态
     * @param id 活动ID
     * @param status 目标状态
     */
    @Update("UPDATE coupon_template SET cleanup_status = #{status} WHERE id = #{id}")
    void updateCleanupStatusById(@Param("id") Long id, @Param("status") int status);

    /**
     * 根据状态查询有效的秒杀活动列表
     * @param status 状态 (UPCOMING, IN_PROGRESS)
     * @return 优惠券模板列表
     */
    List<CouponTemplate> findActiveActivities(String status);

    /**
     *
     * @param id
     * @return
     */
    @Select("SELECT * FROM coupon_template " +
            "WHERE id = #{id} ")
    CouponTemplate findById(@Param("id") Long id);
}