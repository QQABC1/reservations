package com.reservation.utils;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class RedisData<T> {

    private T data; // 实际的业务数据，例如 HotelListVO

    private LocalDateTime expireTime; // 逻辑过期时间
}