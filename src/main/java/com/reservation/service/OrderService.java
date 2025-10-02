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

    /**
     * 获取用户订单
     * @param userId
     * @param status
     * @param page
     * @param pageSize
     * @return
     */
   Result<Map<String,Object>> getUserOrders(Integer userId, String status, int page, int pageSize);

    /**
     * 取消用户订单
     * @param userId
     * @param orderId
     * @return
     */
   Result<OrderVO> cancelOrder(Integer userId, Integer orderId);
    /**
     * 如果订单是待支付状态，则取消订单
     * @param orderId
     */
    void cancelOrderIfPending(Long orderId);

    /**
     * 为已取消的订单释放库存
     * @param orderId
     */
    void releaseStockForOrder(Long orderId);
}
