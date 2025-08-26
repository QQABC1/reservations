package com.reservation.service.impl;

import com.reservation.entity.RoomType;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.RoomTypesMapper;
import com.reservation.service.RoomTypesService;
import com.reservation.utils.Result;
import com.reservation.vo.RoomTypesVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class RoomTypesServiceImpl implements RoomTypesService {
    @Autowired
    RoomTypesMapper roomTypesMapper;

    /**
     * 根据酒店id查询房间类型
     * @param hotelId
     * @return
     */
    @Override
    public Result<List<RoomTypesVO>> getRoomTypesByHotelId(Integer hotelId) {
        // 1. 查询酒店的可用房型（仅active=1的）
        List<RoomType> roomTypes = roomTypesMapper.getRoomTypesByHotelId(hotelId);

        // 2. 处理空数据场景
        if (roomTypes == null || roomTypes.isEmpty()) {
            log.error("酒店ID: {} 未查询到可用房型", hotelId);
            throw new BusinessException("查询不到可用房型");
        }

        // 3. 转换为VO列表（核心步骤）
        List<RoomTypesVO> roomTypesVOList = new ArrayList<>();
        for (RoomType roomType : roomTypes) {
            // 3.1 拆分description字符串为数组
            List<String> descList = new ArrayList<>();
            String originalDesc = roomType.getDescription();
            if (originalDesc != null && !originalDesc.trim().isEmpty()) {
                String[] items = originalDesc.split("，|,"); // 支持中英文逗号拆分
                for (String item : items) {
                    String trimItem = item.trim();
                    if (!trimItem.isEmpty()) {
                        descList.add(trimItem);
                    }
                }
            }

            // 3.2 构建VO对象并添加到列表
            RoomTypesVO vo = RoomTypesVO.builder()
                    .id(roomType.getId())
                    .name(roomType.getName())
                    .price(roomType.getPrice().toString()) // BigDecimal转字符串（确保两位小数，可优化为格式化）
                    .imageUrl(roomType.getImageUrl())
                    .description(descList) // 设置拆分后的数组
                    .build();
            roomTypesVOList.add(vo);
        }

        return Result.success("获取房间类型成功", roomTypesVOList);
    }
}
