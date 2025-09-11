package com.reservation.service.impl;

import com.reservation.entity.Hotel;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.HotelMapper;
import com.reservation.service.HotelService;
import com.reservation.utils.Result;
import com.reservation.vo.HotelCardVO;
import com.reservation.vo.HotelListVO;
import com.reservation.vo.PaginationVO;
import com.reservation.vo.HotelDetailVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 酒店服务实现类
 */
@Slf4j
@Service
public class HotelServiceImpl implements HotelService {
    
    @Autowired
    private HotelMapper hotelMapper;
    
    @Override
    public Result<HotelListVO> getHotelList(String keyword, Integer page, Integer perPage, String city, String sortBy, String sortOrder) {
        try {
            // 参数处理：补全默认值
            if (page == null || page < 1) {
                page = 1;
            }
            if (perPage == null || perPage < 1) {
                perPage = 10;
            }
            if (perPage > 100) {
                perPage = 100; // 限制最大每页数量
            }
            
            // 校验排序字段合法性（防止SQL注入）
            if (sortBy != null && !isValidSortField(sortBy)) {
                sortBy = null;
            }
            if (sortOrder != null && !("asc".equalsIgnoreCase(sortOrder) || "desc".equalsIgnoreCase(sortOrder))) {
                sortOrder = "desc";
            }
            
            // 分页计算
            Integer offset = (page - 1) * perPage;
            
            // 查询总记录数
            Long totalItems = hotelMapper.countHotels(city);
            
            // 计算总页数
            Integer totalPages = (int) Math.ceil((double) totalItems / perPage);
            
            // 分页查询酒店列表
            List<Hotel> hotels = hotelMapper.findHotelsWithPagination(keyword, offset, perPage, city, sortBy, sortOrder);
            
            // 数据转换：将数据库实体转换为前端展示VO
            List<HotelCardVO> hotelCardVOs = convertToHotelCardVOs(hotels);
            
            // 组装分页信息
            PaginationVO pagination = new PaginationVO(page, totalPages, totalItems, perPage);
            
            // 响应组装
            HotelListVO hotelListVO = new HotelListVO(pagination, hotelCardVOs);
            
            return Result.success("获取成功", hotelListVO);
            
        } catch (Exception e) {
            log.error("查询酒店列表失败", e);
            throw new BusinessException("查询酒店列表失败");
        }
    }

    /**
     * 根据酒店id查询详细页面
     * @param hotel_id
     * @return
     */
    @Override
    public Result<HotelDetailVO> getHotel(Integer hotel_id) {
        Hotel hotel = hotelMapper.findById(hotel_id);
        if (hotel == null) {
            throw new BusinessException("酒店不存在");
        }

        // 计算最低价
        java.math.BigDecimal minPrice = hotelMapper.findMinRoomPriceByHotelId(hotel_id);
        if (minPrice == null) {
            minPrice = hotel.getPriceCurrent();
        }

        // 组装详情VO
        HotelDetailVO vo = new HotelDetailVO();
        vo.setId(hotel.getId());
        vo.setName(hotel.getName());
        vo.setAddress(hotel.getAddress());
        vo.setTodayMinPrice(minPrice);

        java.util.List<String> images = new java.util.ArrayList<>();
        if (hotel.getImageUrl() != null && !hotel.getImageUrl().isEmpty()) images.add(hotel.getImageUrl());
        if (hotel.getImageUrl2() != null && !hotel.getImageUrl2().isEmpty()) images.add(hotel.getImageUrl2());
        if (hotel.getImageUrl3() != null && !hotel.getImageUrl3().isEmpty()) images.add(hotel.getImageUrl3());
        vo.setImages(images);

        java.util.List<String> highlights = new java.util.ArrayList<>();
        if (hotel.getDescription() != null && !hotel.getDescription().trim().isEmpty()) {
            for (String item : hotel.getDescription().split("，|,")) {
                String t = item.trim();
                if (!t.isEmpty()) highlights.add(t);
            }
        }
        vo.setHighlights(highlights);

        return Result.success("成功查询", vo);
    }

    /**
     * 校验排序字段合法性
     */
    private boolean isValidSortField(String sortBy) {
        return "price".equals(sortBy) || "rating".equals(sortBy) || "created_at".equals(sortBy);
    }
    
    /**
     * 将Hotel实体转换为HotelCardVO
     */
    private List<HotelCardVO> convertToHotelCardVOs(List<Hotel> hotels) {
        List<HotelCardVO> result = new ArrayList<>();
        
        for (Hotel hotel : hotels) {
            HotelCardVO vo = new HotelCardVO();
            vo.setId(hotel.getId());
            vo.setName(hotel.getName());
            vo.setCity(hotel.getCity());
            vo.setAddress(hotel.getAddress());
            vo.setRating(hotel.getRating());
            vo.setPriceCurrent(hotel.getPriceCurrent());
            vo.setOriginalPrice(hotel.getOriginalPrice());
            vo.setRoomsLeft(hotel.getRoomsLeft());
            vo.setImageUrl(hotel.getImageUrl());
            
            // 处理标签字符串转数组，空值处理
            if (hotel.getTags() != null && !hotel.getTags().trim().isEmpty()) {
                List<String> tags = Arrays.asList(hotel.getTags().split(","));
                // 去除空白字符
                List<String> cleanTags = new ArrayList<>();
                for (String tag : tags) {
                    String cleanTag = tag.trim();
                    if (!cleanTag.isEmpty()) {
                        cleanTags.add(cleanTag);
                    }
                }
                vo.setTags(cleanTags);
            } else {
                vo.setTags(new ArrayList<>());
            }
            
            result.add(vo);
        }
        
        return result;
    }
}