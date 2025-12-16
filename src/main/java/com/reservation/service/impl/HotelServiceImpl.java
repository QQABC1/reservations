package com.reservation.service.impl;

import com.reservation.dto.request.AvailableHotelSearchRequest;
import com.reservation.dto.request.HotelUpdateRequest;
import com.reservation.dto.request.NearbyHotelRequest;
import com.reservation.entity.Hotel;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.HotelMapper;
import com.reservation.mapper.RoomStockMapper;
import com.reservation.mapper.RoomTypesMapper;
import com.reservation.service.HotelService;
import com.reservation.utils.Result;
import com.reservation.vo.HotelCardVO;
import com.reservation.vo.HotelListVO;
import com.reservation.vo.PaginationVO;
import com.reservation.vo.HotelDetailVO;
import com.reservation.vo.HotelCardWithDistanceVO;
import com.reservation.vo.NearbyHotelListVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.relational.core.sql.In;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import com.reservation.utils.RedisCacheClient;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;
/**
 * 酒店服务实现类
 */
@Slf4j
@Service
public class HotelServiceImpl implements HotelService {
    
    @Autowired
    private HotelMapper hotelMapper;
    @Autowired private RoomStockMapper roomStockMapper;
    @Autowired private RoomTypesMapper roomTypesMapper;
    @Autowired
    private RedisCacheClient redisCacheClient; // 注入我们的新工具类
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 关键点 1：注入自身代理对象
     * 为什么？因为在同一个类中直接调用 this.method() 会绕过 Spring 的 AOP 代理，
     * 导致 @Cacheable 注解失效。注入 self 后，调用 self.method() 就会经过代理，触发缓存逻辑。
     * 加上 @Lazy 是为了防止循环依赖报错。
     */
    @Autowired
    @Lazy
    private HotelService self;

    public static final String CACHE_HOTEL_LIST_KEY_PREFIX = "cache:hotel:list:";
    public static final long CACHE_HOTEL_LIST_TTL = 30L;

    @Override
    public Result<HotelListVO> getHotelList(String keyword, Integer page, Integer perPage, String city, String sortBy, String sortOrder) {

        // --- 已修正 Lambda 变量问题 ---

        // 1. 定义一组新的局部变量，用于接收处理过默认值后的参数
        Integer finalPage = (page == null || page < 1) ? 1 : page;
        Integer finalPerPage = (perPage == null || perPage < 1) ? 10 : perPage;
        if (finalPerPage > 100) finalPerPage = 100;

        String finalSortOrder = (sortOrder == null || (!"asc".equalsIgnoreCase(sortOrder) && !"desc".equalsIgnoreCase(sortOrder)))
                ? "desc"
                : sortOrder;

        // 将方法参数本身也赋给 final 变量，以在 Lambda 中使用
        final String finalKeyword = keyword;
        final String finalCity = city;
        final String finalSortBy = sortBy;
        final Integer finalPerPage1 = finalPerPage;
        // 2. 使用这些 "事实上的 final" 变量来生成缓存Key
        String cacheKey = CACHE_HOTEL_LIST_KEY_PREFIX +
                finalCity + ":" + finalPage + ":" + finalPerPage + ":" + finalKeyword + ":" + finalSortBy + ":" + finalSortOrder;

        // 3. 调用缓存客户端
        HotelListVO hotelListVO = redisCacheClient.queryWithLogicalExpire(
                cacheKey,
                HotelListVO.class,
                // --- 关键修正：在 Lambda 表达式中，使用新的 final 变量 ---
                (id) -> queryHotelListFromDB(finalKeyword, finalPage, finalPerPage1, finalCity, finalSortBy, finalSortOrder),
                null,
                CACHE_HOTEL_LIST_TTL,
                TimeUnit.MINUTES
        );

        // 4. 后续逻辑保持不变
        if (hotelListVO == null) {
            log.warn("缓存未命中 (非热点数据): {}", cacheKey);
            // 如果缓存未命中，也使用 final 变量进行数据库查询
            hotelListVO = queryHotelListFromDB(finalKeyword, finalPage, finalPerPage, finalCity, finalSortBy, finalSortOrder);

            if (hotelListVO == null || hotelListVO.getItems() == null || hotelListVO.getItems().isEmpty()) {
                return Result.success("未查询到相关酒店", new HotelListVO());
            }
        }

        return Result.success("获取成功", hotelListVO);
    }
    /**
     * 将原始的数据库查询逻辑封装成一个独立的方法，便于复用
     */
    public HotelListVO queryHotelListFromDB(String keyword, Integer page, Integer perPage, String city, String sortBy, String sortOrder) {
        try {
            // (这里的代码就是您原来的实现，只是被抽离出来了)
            // 参数处理：补全默认值
            if (page == null || page < 1) page = 1;
            if (perPage == null || perPage < 1) perPage = 10;
            if (perPage > 100) perPage = 100;
            // 关键修正：将数据库(或XML)中的隐式默认排序规则，显式地应用到变量上
            if (sortOrder == null || (!"asc".equalsIgnoreCase(sortOrder) && !"desc".equalsIgnoreCase(sortOrder))) {
                sortOrder = "desc";
            }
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
        // 调用带有缓存功能的方法（注意是调用 self.xxx）
        HotelDetailVO vo = self.getHotelDetailData(hotel_id);

        // 缓存层返回 null，说明数据库里也没这个酒店
        if (vo == null) {
            // 这里抛出异常，拦截器会处理，返回错误信息给前端
            // 此时缓存中已经存了 null 值，下次请求不会再查数据库
            throw new BusinessException("酒店不存在");
        }

        return Result.success("成功查询", vo);
    }
    /**
     * 关键点 2：实际的数据查询方法
     * 负责：查库 -> 组装 VO
     * 亮点：
     * 1. @Cacheable: 开启多级缓存 (L1 Caffeine -> L2 Redis -> DB)
     * 2. 返回 null: 当酒店不存在时返回 null，配合 MultiLevelCache 缓存空值，完美解决缓存穿透。
     *
     * 注意：这个方法需要在 HotelService 接口中定义，或者修饰符为 public 才能被 AOP 拦截（取决于代理模式）
     * 建议在 HotelService 接口中也添加这个方法定义。
     */
    @Override // 确保在 Interface 中添加了此方法定义
    @Cacheable(value = "hotel", key = "#hotel_id")
    public HotelDetailVO getHotelDetailData(Integer hotel_id) {
        // 1. 查询数据库实体
        Hotel hotel = hotelMapper.findById(hotel_id);

        // 数据库没有，直接返回 null，让缓存层记录这个空值
        if (hotel == null) {
            return null;
        }

        // 2. 计算最低价 (聚合查询，也是昂贵操作，缓存后收益大)
        BigDecimal minPrice = hotelMapper.findMinRoomPriceByHotelId(hotel_id);
        if (minPrice == null) {
            minPrice = hotel.getPriceCurrent();
        }

        // 3. 组装详情 VO (原有逻辑)
        HotelDetailVO vo = new HotelDetailVO();
        vo.setId(hotel.getId());
        vo.setName(hotel.getName());
        vo.setAddress(hotel.getAddress());
        vo.setTodayMinPrice(minPrice);

        // 处理图片
        List<String> images = new ArrayList<>();
        if (hotel.getImageUrl() != null && !hotel.getImageUrl().isEmpty()) images.add(hotel.getImageUrl());
        if (hotel.getImageUrl2() != null && !hotel.getImageUrl2().isEmpty()) images.add(hotel.getImageUrl2());
        if (hotel.getImageUrl3() != null && !hotel.getImageUrl3().isEmpty()) images.add(hotel.getImageUrl3());
        vo.setImages(images);

        // 处理亮点
        List<String> highlights = new ArrayList<>();
        if (hotel.getDescription() != null && !hotel.getDescription().trim().isEmpty()) {
            // 支持中文逗号和英文逗号分割
            for (String item : hotel.getDescription().split("，|,")) {
                String t = item.trim();
                if (!t.isEmpty()) highlights.add(t);
            }
        }
        vo.setHighlights(highlights);

        return vo;
    }

    @Override
    public Result<HotelListVO> getAvailableHotelList(AvailableHotelSearchRequest request) {
        // 1. 计算需要检查的总天数
        long totalDays = ChronoUnit.DAYS.between(request.getDateFrom(), request.getDateTo());
        if (totalDays <= 0) {
            // 理论上在 Controller 层已校验，此处为防御性编程
            return Result.success("");
        }

        // 2.【核心】从 RoomStockMapper 找出在此期间内完全可用的房型ID
        List<Long> availableRoomTypeIds = roomStockMapper.findAvailableRoomTypeIds(
                request.getDateFrom(),
                request.getDateTo(),
                totalDays
        );

        // 如果没有任何房型满足连续N天可用，直接返回空结果
        if (availableRoomTypeIds == null || availableRoomTypeIds.isEmpty()) {
            return Result.error( "没有可用的房间类型");
        }

        // 3. 根据可用的房型ID，获取不重复的酒店ID
        List<Long> availableHotelIds = roomTypesMapper.findHotelIdsByRoomTypeIds(availableRoomTypeIds);

        if (availableHotelIds == null || availableHotelIds.isEmpty()) {
           return Result.error( "没有可用的酒店");
        }

        // 4. 使用可用酒店ID列表，结合其他筛选条件进行最终查询和分页
        int offset = (request.getPage() - 1) * request.getPerPage();

        List<Hotel> hotels = hotelMapper.findAvailableHotelsPaginated(
                availableHotelIds, // 关键的过滤条件
                request.getKeyword(),
                request.getCity(),
                request.getSortBy(),
                request.getSortOrder(),
                request.getPerPage(),
                offset
        );

        long totalHotels = hotelMapper.countAvailableHotels(
                availableHotelIds,
                request.getKeyword(),
                request.getCity()
        );

        // 5. 组装返回结果

        // 5.1 复用已有的辅助方法，将 Hotel 实体列表转换为 VO 列表
        List<HotelCardVO> hotelCardVOs = convertToHotelCardVOs(hotels);

        // 5.2 计算总页数
        int totalPages = (int) Math.ceil((double) totalHotels / request.getPerPage());

        // 5.3 创建分页信息VO
        PaginationVO pagination = new PaginationVO(
                request.getPage(), // 当前页码
                totalPages,        // 总页数
                totalHotels,       // 总记录数
                request.getPerPage() // 每页数量
        );

        // 5.4 创建最终的列表VO，并设置分页信息和酒店列表
        HotelListVO hotelListVO = new HotelListVO();
        hotelListVO.setPagination(pagination);
        hotelListVO.setItems(hotelCardVOs);

        return Result.success("查询可用酒店成功", hotelListVO);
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

    @Override
    public NearbyHotelListVO getNearbyHotels(NearbyHotelRequest request) {
        Point userPoint = new Point(request.getLongitude(), request.getLatitude());
        Distance radius = new Distance(request.getRadius(), Metrics.KILOMETERS);
        Circle circle = new Circle(userPoint, radius);
        RedisGeoCommands.GeoRadiusCommandArgs args = RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                .includeDistance()
                .sortAscending();
        GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo()
                .radius(LocationServiceImpl.HOTEL_GEO_KEY, circle, args);
        if (results == null || results.getContent().isEmpty()) {
            PaginationVO pagination = new PaginationVO(1, 0, 0L, 0);
            return new NearbyHotelListVO(pagination, java.util.Collections.emptyList());
        }
        java.util.List<Integer> hotelIds = new java.util.ArrayList<>();
        java.util.Map<Integer, Double> distanceMap = new java.util.HashMap<>();
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> r : results) {
            Integer hotelId = Integer.parseInt(r.getContent().getName());
            hotelIds.add(hotelId);
            distanceMap.put(hotelId, r.getDistance().getValue());
        }
        java.util.List<Hotel> hotelsFromDb = hotelMapper.findHotelsByIds(hotelIds);
        java.util.Map<Integer, HotelCardWithDistanceVO> hotelVoMap = new java.util.HashMap<>();
        for (Hotel hotel : hotelsFromDb) {
            HotelCardWithDistanceVO vo = new HotelCardWithDistanceVO();
            vo.setId(hotel.getId());
            vo.setName(hotel.getName());
            vo.setAddress(hotel.getAddress());
            vo.setRating(hotel.getRating());
            vo.setPriceCurrent(hotel.getPriceCurrent());
            vo.setImageUrl(hotel.getImageUrl());
            if (hotel.getTags() != null && !hotel.getTags().isEmpty()) {
                vo.setTags(java.util.Arrays.asList(hotel.getTags().split(",")));
            } else {
                vo.setTags(new java.util.ArrayList<>());
            }
            Double d = distanceMap.get(hotel.getId());
            if (d != null) {
                vo.setDistanceKm(Math.round(d * 100.0) / 100.0);
            }
            hotelVoMap.put(vo.getId(), vo);
        }
        java.util.List<HotelCardWithDistanceVO> sortedHotelVos = new java.util.ArrayList<>();
        for (Integer id : hotelIds) {
            HotelCardWithDistanceVO vo = hotelVoMap.get(id);
            if (vo != null) sortedHotelVos.add(vo);
        }
        if ("rating".equalsIgnoreCase(request.getSortBy())) {
            sortedHotelVos.sort(java.util.Comparator.comparing(HotelCardWithDistanceVO::getRating, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
        } else if ("price".equalsIgnoreCase(request.getSortBy())) {
            sortedHotelVos.sort(java.util.Comparator.comparing(HotelCardWithDistanceVO::getPriceCurrent));
        }
        int totalItems = sortedHotelVos.size();
        int pageStart = (request.getPage() - 1) * request.getPageSize();
        int pageEnd = Math.min(pageStart + request.getPageSize(), totalItems);
        int totalPages = (int) Math.ceil(totalItems / (double) request.getPageSize());
        if (pageStart >= totalItems) {
            PaginationVO pagination = new PaginationVO(request.getPage(), totalPages, (long) totalItems, request.getPageSize());
            return new NearbyHotelListVO(pagination, java.util.Collections.emptyList());
        }
        java.util.List<HotelCardWithDistanceVO> paginatedList = sortedHotelVos.subList(pageStart, pageEnd);
        PaginationVO pagination = new PaginationVO(request.getPage(), totalPages, (long) totalItems, request.getPageSize());
        return new NearbyHotelListVO(pagination, paginatedList);
    }

    /**
     * 更新酒店信息
     *
     * @CacheEvict 原理解析：
     * 1. value = "hotel": 指定操作名为 "hotel" 的 Cache 实例
     * 2. key = "#id": 指定要删除的缓存 Key (传入 Integer id=1，key 就是 1)
     */
    @Override
    @Transactional(rollbackFor = Exception.class) // 保证数据库操作的原子性
    @CacheEvict(value = "hotel", key = "#id")
    public void updateHotel(Integer id, HotelUpdateRequest request) {
        // 1. 检查酒店是否存在
        // 注意：hotelMapper.selectById 需要支持 Integer 参数
        Hotel hotel = hotelMapper.findById(id);
        if (hotel == null) {
            throw new BusinessException("酒店不存在");
        }

        log.info("开始更新酒店信息, id={}", id);

        // 2. 更新实体对象
        if (request.getName() != null) hotel.setName(request.getName());
        if (request.getAddress() != null) hotel.setAddress(request.getAddress());
        if (request.getDescription() != null) hotel.setDescription(request.getDescription());
        if (request.getImageUrl() != null) hotel.setImageUrl(request.getImageUrl());

        // 3. 更新数据库
        hotelMapper.updateById(hotel);

        log.info("数据库更新完成，AOP 将自动触发缓存清理...");
    }
}
