package com.reservation.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomTypesVO {
    private Integer id; // 房型ID
    private String name; // 房型名称
    private String price; // 价格（字符串格式，保留两位小数）
    private String imageUrl; // 房型图片URL
    private List<String> description; // 拆分后的描述数组
}