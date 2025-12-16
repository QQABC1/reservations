package com.reservation.service;

import com.reservation.dto.request.AvailableHotelSearchRequest;
import com.reservation.dto.request.HotelUpdateRequest;
import com.reservation.dto.request.NearbyHotelRequest;
import com.reservation.entity.Hotel;
import com.reservation.utils.Result;
import com.reservation.vo.HotelListVO;
import com.reservation.vo.HotelDetailVO;
import com.reservation.vo.NearbyHotelListVO;

/**
 * 酒店服务接口
 */
public interface HotelService {

    /**
     * 分页查询酒店列表
     * @param keyword 搜索关键词
     * @param page 当前页码
     * @param perPage 每页大小
     * @param city 城市筛选
     * @param sortBy 排序字段
     * @param sortOrder 排序方向
     * @return 酒店列表响应
     */
    Result<HotelListVO> getHotelList(String keyword, Integer page, Integer perPage, String city, String sortBy, String sortOrder);

    /**
     *酒店详情页面获取
     * @param hotel_id
     * @return
     */
    Result<HotelDetailVO> getHotel(Integer hotel_id);
    // 以便 AOP 代理能正常工作
    HotelDetailVO getHotelDetailData(Integer hotel_id);

    /**
     * 按日期范围搜索可预订的酒店列表
     * @param request 包含日期和其他筛选条件的请求对象
     * @return 酒店列表及分页信息
     */
    Result<HotelListVO> getAvailableHotelList(AvailableHotelSearchRequest request);

    NearbyHotelListVO getNearbyHotels(NearbyHotelRequest request);

    /**
     * 更新酒店信息并清理缓存
     * @param id 酒店ID (Integer)
     * @param request 更新内容
     */
    void updateHotel(Integer id, HotelUpdateRequest request);

}
