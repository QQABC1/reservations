package com.reservation.service.impl;

import com.reservation.dto.request.OrderSubmitRequest;
import com.reservation.entity.Hotel;
import com.reservation.entity.Order;
import com.reservation.entity.Room;
import com.reservation.entity.RoomType;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.HotelMapper;
import com.reservation.mapper.OrderMapper;
import com.reservation.mapper.RoomMapper;
import com.reservation.mapper.RoomTypesMapper;
import com.reservation.service.OrderService;
import com.reservation.utils.Result;
import com.reservation.vo.OrderPayVO;
import com.reservation.vo.OrderSubmitVO;
import com.reservation.vo.OrderVO;
import com.reservation.vo.PaginationVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private RoomTypesMapper roomTypeMapper;
    @Autowired
    private RoomMapper roomMapper;
    @Autowired
    private HotelMapper hotelMapper;

    @Override
    @Transactional
    public Result<OrderSubmitVO> submitOrder(OrderSubmitRequest request,HttpServletRequest httpServletRequest) {
        // 1. 基础参数校验（无注解方式）
        if (request.getHotelId() == null) {
            throw new BusinessException("酒店ID不能为空");
        }
        if (request.getRoomTypeId() == null) {
            throw new BusinessException("房型ID不能为空");
        }
        if (request.getUserName() == null || request.getUserName().trim().isEmpty()) {
            throw new BusinessException("住客姓名不能为空");
        }
        if (request.getUserPhone() == null || request.getUserPhone().trim().isEmpty()) {
            throw new BusinessException("联系电话不能为空");
        }
        if (request.getDateFrom() == null || request.getDateTo() == null) {
            throw new BusinessException("入住和离店日期不能为空");
        }
        if (request.getDateTo().isBefore(request.getDateFrom()) || request.getDateTo().isEqual(request.getDateFrom())) {
            throw new BusinessException("离店日期必须晚于入住日期");
        }

        Integer userId = (Integer) httpServletRequest.getAttribute("userId");

        // 3. 库存检查：查询指定日期范围内已预订的房间数量
        long bookedCount = orderMapper.countBookedRooms(
                request.getRoomTypeId(),
                request.getDateFrom(),
                request.getDateTo()
        );
        // 查询该房型的总房间数
        long totalRooms = roomMapper.countByRoomTypeId(request.getRoomTypeId());
        if (totalRooms == 0) {
            throw new BusinessException("该房型不存在");
        }
        if (bookedCount >= totalRooms) {
            throw new BusinessException("您所选的日期范围内，该房型已被订完");
        }

        // 4. 价格计算
        BigDecimal pricePerNight = roomTypeMapper.selectPriceById(request.getRoomTypeId());
        if (pricePerNight == null) {
            throw new BusinessException("房型价格不存在");
        }
        // 计算入住天数（离店-入住）
        long days = ChronoUnit.DAYS.between(request.getDateFrom(), request.getDateTo());
        if (days <= 0) {
            throw new BusinessException("入住天数必须大于0");
        }
        BigDecimal totalAmount = pricePerNight.multiply(BigDecimal.valueOf(days));

        // 5. 查询酒店和房型名称（用于返回VO）
        Hotel hotel = hotelMapper.findById(request.getHotelId());
        String hotelName = hotel.getName();
        if (hotelName == null) {
            throw new BusinessException("酒店不存在");
        }
        String roomTypeName = roomTypeMapper.selectNameById(request.getRoomTypeId());
        if (roomTypeName == null) {
            throw new BusinessException("房型名称不存在");
        }

        // 6. 创建订单记录
        Order order = new Order();
        order.setUserId(userId);
        order.setUserName(request.getUserName());
        order.setUserPhone(request.getUserPhone());
        order.setHotelId(request.getHotelId());
        order.setRoomTypeId(request.getRoomTypeId());
        order.setStatus(Order.OrderStatus.PENDING_PAYMENT); // 状态设为待支付
        order.setAmount(totalAmount);
        order.setDateFrom(request.getDateFrom());
        order.setDateTo(request.getDateTo());
        order.setCreatedAt(LocalDateTime.now()); // 设置创建时间

        // 插入订单
        orderMapper.insert(order);
        if (order.getId() == null) {
            throw new BusinessException("订单创建失败，请重试");
        }

        // 7. 构建返回VO
        OrderSubmitVO vo = OrderSubmitVO.builder()
                .orderId(order.getId())
                .amount(totalAmount)
                .hotelName(hotelName)
                .roomTypeName(roomTypeName)
                .dateFrom(request.getDateFrom())
                .dateTo(request.getDateTo())
                .build();

        return Result.success("订单创建成功，请尽快支付", vo);
    }

    @Override
    @Transactional
    public Result<OrderPayVO> payOrder(Integer orderId, HttpServletRequest httpServletRequest) {
        // 1. 获取用户ID
        Integer userId = (Integer) httpServletRequest.getAttribute("userId");
        if (userId == null) {
            throw new BusinessException("用户未登录");
        }

        // 2. 查找订单
        Order order = orderMapper.findByIdAndUserId(orderId, userId);
        if (order == null) {
            throw new BusinessException("该订单不存在或您无权操作此订单");
        }

        // 3. 检查订单状态
        if (!Order.OrderStatus.PENDING_PAYMENT.equals(order.getStatus())) {
            throw new BusinessException("该订单不存在或已支付/已取消");
        }

        // 4. 查找可用房间并分配
        List<Room> availableRooms = roomMapper.findAvailableRoomsByRoomTypeId(order.getRoomTypeId());
        Integer assignedRoomId = null;
        
        if (!availableRooms.isEmpty()) {
            Room room = availableRooms.get(0);
            assignedRoomId = room.getId();
            
            // 分配房间给订单
            roomMapper.assignRoomToOrder(assignedRoomId, orderId);
            
            // 更新房间状态为不可用
            roomMapper.updateRoomStatus(assignedRoomId, false);

            //更新酒店剩余房间量
        }

        // 5. 更新订单状态为已预订
        int updateResult = orderMapper.updateOrderStatus(orderId, Order.OrderStatus.BOOKED.name().toLowerCase());
        if (updateResult <= 0) {
            throw new BusinessException("订单状态更新失败");
        }

        // 6. 构建返回VO
        String payTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        OrderPayVO vo = OrderPayVO.builder()
                .orderId(orderId)
                .status("已预订")
                .roomId(assignedRoomId)
                .payTime(payTime)
                .build();

        return Result.success("支付成功，预订已确认！", vo);
    }

    @Override
    public Result<Map<String, Object>> getUserOrders(Integer userId, String status, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        // 查询分页列表
        List<OrderVO> orders = orderMapper.findOrdersByUserIdAndStatus(userId, status, offset, pageSize);

        // 查询总数
        long totalItems = orderMapper.countOrdersByUserIdAndStatus(userId, status);

        // 组装分页信息
        PaginationVO pagination = new PaginationVO();
        pagination.setCurrentPage(page);
        pagination.setPerPage(pageSize);
        pagination.setTotalItems(totalItems);
        pagination.setTotalPages((int) Math.ceil((double) totalItems / pageSize));

        // 组装最终返回数据
        Map<String, Object> data = new HashMap<>();
        data.put("items", orders);
        data.put("pagination", pagination);
        return Result.success("查找订单成功",data);
    }

    @Override
    @Transactional
    public Result<OrderVO> cancelOrder(Integer userId, Integer orderId) {
        Order order = orderMapper.findOrderById(orderId);

        if (order == null) {
            throw new BusinessException( "订单不存在");
        }

        // 权限校验：确保用户只能取消自己的订单
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException("无权操作该订单");
        }


        // 更新订单状态为 CANCELLED
        orderMapper.updateOrderStatus(orderId, "CANCELLED");

        // 在这里可以添加释放库存的逻辑
        // ...

        return Result.success("订单取消成功");
    }
}