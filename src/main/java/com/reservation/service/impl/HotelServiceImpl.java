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
import com.reservation.utils.RedisCacheClient;
import java.util.concurrent.TimeUnit;
/**
 * 酒店服务实现类
 */
@Slf4j
@Service
public class HotelServiceImpl implements HotelService {
    
    @Autowired
    private HotelMapper hotelMapper;
    @Autowired
    private RedisCacheClient redisCacheClient; // 注入我们的新工具类

    // 定义酒店列表缓存的Key前缀
    public static final String CACHE_HOTEL_LIST_KEY_PREFIX = "cache:hotel:list:";
    // 定义缓存的逻辑过期时间
    public static final long CACHE_HOTEL_LIST_TTL = 30L;

    @Override
    public Result<HotelListVO> getHotelList(String keyword, Integer page, Integer perPage, String city, String sortBy, String sortOrder) {

        // 1. 生成动态的缓存Key
        // Key必须包含所有查询参数，确保不同查询条件的缓存相互独立
        String cacheKey = CACHE_HOTEL_LIST_KEY_PREFIX + city + ":" + page + ":" + perPage + ":" + keyword + ":" + sortBy + ":" + sortOrder;

        // 2. 调用封装好的缓存查询方法
        // 参数1: 缓存Key
        // 参数2: 返回的数据类型
        // 参数3: 缓存未命中或逻辑过期时，从数据库查询数据的逻辑 (Lambda表达式)
        // 参数4: 传递给Lambda表达式的参数 (这里我们不需要特定ID，可以传null或任意值)
        // 参数5 & 6: 逻辑过期时间设置
        HotelListVO hotelListVO = redisCacheClient.queryWithLogicalExpire(
                cacheKey,
                HotelListVO.class,
                (id) -> queryHotelListFromDB(keyword, page, perPage, city, sortBy, sortOrder), // 数据库查询逻辑
                null, // id参数在这里用不上，传null
                CACHE_HOTEL_LIST_TTL,
                TimeUnit.MINUTES
        );

        // 3. 处理缓存查询结果
        if (hotelListVO == null) {
            // 如果缓存中完全没有数据（例如，服务冷启动且未预热），则执行一次数据库查询
            log.info("缓存未命中，直接查询数据库: {}", cacheKey);
            hotelListVO = queryHotelListFromDB(keyword, page, perPage, city, sortBy, sortOrder);
            if (hotelListVO == null || hotelListVO.getItems().isEmpty()) {
                // 数据库也没查到，可以返回空结果
                return Result.success("未查询到相关酒店", new HotelListVO());
            }
            // 将首次查询结果写入缓存（带逻辑过期）
            redisCacheClient.setWithLogicalExpire(cacheKey, hotelListVO, CACHE_HOTEL_LIST_TTL, TimeUnit.MINUTES);
        }

        return Result.success("获取成功", hotelListVO);
    }
    /**
     * 将原始的数据库查询逻辑封装成一个独立的方法，便于复用
     */
    private HotelListVO queryHotelListFromDB(String keyword, Integer page, Integer perPage, String city, String sortBy, String sortOrder) {
        try {
            // (这里的代码就是您原来的实现，只是被抽离出来了)
            // 参数处理：补全默认值
            if (page == null || page < 1) page = 1;
            if (perPage == null || perPage < 1) perPage = 10;
            if (perPage > 100) perPage = 100;

            // 校验排序字段...
            if (sortBy != null && !isValidSortField(sortBy)) sortBy = null;
            if (sortOrder != null && !("asc".equalsIgnoreCase(sortOrder) || "desc".equalsIgnoreCase(sortOrder))) sortOrder = "desc";

            Integer offset = (page - 1) * perPage;
            Long totalItems = hotelMapper.countHotels(city);
            if (totalItems == 0) {
                return new HotelListVO(); // 提前返回，避免无效查询
            }
            Integer totalPages = (int) Math.ceil((double) totalItems / perPage);
            List<Hotel> hotels = hotelMapper.findHotelsWithPagination(keyword, offset, perPage, city, sortBy, sortOrder);
            List<HotelCardVO> hotelCardVOs = convertToHotelCardVOs(hotels);
            PaginationVO pagination = new PaginationVO(page, totalPages, totalItems, perPage);

            return new HotelListVO(pagination, hotelCardVOs);

        } catch (Exception e) {
            log.error("查询酒店列表数据库失败", e);
            // 这里可以返回null或抛出异常，由上层处理
            return null;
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