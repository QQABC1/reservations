package com.reservation.controller;


import com.reservation.dto.request.OrderSubmitRequest;
import com.reservation.service.OrderService;
import com.reservation.utils.BaseContext;
import com.reservation.utils.Result;
import com.reservation.vo.OrderPayVO;
import com.reservation.vo.OrderSubmitVO;
import com.reservation.vo.OrderVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    @Autowired
    private OrderService orderService;

    /**
     * 提交订单
     * @param orderSubmitRequest
     * @return
     */
    @PostMapping
    public ResponseEntity<Result<OrderSubmitVO>> submitOrder(@RequestBody OrderSubmitRequest orderSubmitRequest,HttpServletRequest httpServletRequest){

        log.info("提交的OrderDTO:{}",orderSubmitRequest);
        Result<OrderSubmitVO> result = orderService.submitOrder(orderSubmitRequest,httpServletRequest);

        return ResponseEntity.status(200).body(result);
    }

    /**
     * 支付订单
     * @param orderId 订单ID
     * @param httpServletRequest HTTP请求
     * @return 支付结果
     */
    @PostMapping("/{orderId}/pay")
    public ResponseEntity<Result<OrderPayVO>> payOrder(@PathVariable Integer orderId, HttpServletRequest httpServletRequest) {
        log.info("支付订单，订单ID: {}", orderId);
        Result<OrderPayVO> result = orderService.payOrder(orderId, httpServletRequest);
        return ResponseEntity.status(200).body(result);
    }
    /**
     * 获取用户订单列表
     */
    @GetMapping
    public ResponseEntity<Result<Map<String,Object>>> getUserOrders(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest httpServletRequest
    ) {

        // 从SecurityContext或Token中获取当前登录的用户ID
        String currentUserIdStr = (String) httpServletRequest.getAttribute("userId");
        // 如果后续需要 Integer，再手动转换
        Integer currentUserId = Integer.parseInt(currentUserIdStr); // 假设当前用户ID为1
        Result<Map<String,Object>> result = orderService.getUserOrders(currentUserId, status, page, pageSize);
        return ResponseEntity.status(200).body(result);
    }

    /**
     * 取消订单
     */
    @PutMapping("/{orderId}/cancel")
    public Result<OrderVO> cancelOrder(@PathVariable Integer orderId, HttpServletRequest httpServletRequest) {

        // 获取当前登录的用户ID
        Integer currentUserId = BaseContext.getCurrentId();

        return orderService.cancelOrder(currentUserId, orderId);
    }


}
