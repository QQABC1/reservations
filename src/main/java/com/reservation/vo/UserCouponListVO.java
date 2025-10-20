package com.reservation.vo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserCouponListVO {
    private PaginationVO pagination;
    private List<UserCouponVO> coupons;
}
