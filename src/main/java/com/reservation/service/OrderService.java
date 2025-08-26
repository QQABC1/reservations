package com.reservation.service;

import com.reservation.dto.request.LoginRequest;
import com.reservation.dto.request.OrderSubmitRequest;
import com.reservation.dto.request.RegisterRequest;
import com.reservation.dto.response.UserInfoResponse;
import com.reservation.utils.Result;
import com.reservation.vo.OrderPayVO;
import com.reservation.vo.OrderSubmitVO;
import com.reservation.vo.OrderVO;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;


public interface OrderService {
    /**
     * 提交订单
     * @param request
     * @return
     */
   Result<OrderSubmitVO> submitOrder(OrderSubmitRequest request, HttpServletRequest httpServletRequest);

    /**
     * 支付订单
     * @param orderId 订单ID
     * @param httpServletRequest HTTP请求
     * @return 支付结果
     */
   Result<OrderPayVO> payOrder(Integer orderId, HttpServletRequest httpServletRequest);

   Result<Map<String,Object>> getUserOrders(Integer userId, String status, int page, int pageSize);
   Result<OrderVO> cancelOrder(Integer userId, Integer orderId);

}
