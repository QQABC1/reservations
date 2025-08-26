package com.reservation.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

// 用户状态枚举：管理用户账号状态
@Getter
@AllArgsConstructor
public enum UserStatusEnum {
    NORMAL(1, "正常"),
    DISABLED(0, "禁用");

    private final Integer code; // 状态码
    private final String desc;  // 状态描述

    // 检查用户是否正常
    public static boolean isNormal(Integer code) {
        return NORMAL.getCode().equals(code);
    }
}
    