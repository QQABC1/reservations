package com.reservation.service.impl;

import com.reservation.dto.request.OrderSubmitRequest;
import com.reservation.entity.Hotel;
import com.reservation.entity.Order;
import com.reservation.entity.Room;
import com.reservation.entity.RoomType;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.*;
import com.reservation.service.OrderService;
import com.reservation.utils.BaseContext;
import com.reservation.utils.Result;
import com.reservation.vo.OrderPayVO;
import com.reservation.vo.OrderSubmitVO;
import com.reservation.vo.OrderVO;
import com.reservation.vo.PaginationVO;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@Slf4j
public class OrderServiceImpl implements OrderService {

    // 注入所有需要的 Mapper
    @Autowired private OrderMapper orderMapper;
    @Autowired private RoomMapper roomMapper;
    @Autowired private RoomTypesMapper roomTypeMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private RoomStockMapper roomStockMapper; // 新增

    @Autowired
    private RedissonClient redissonClient; // 注入 Redisson

    @Autowired
    private StringRedisTemplate stringRedisTemplate; // 注入 RedisTemplate

    // 定义常量
    private static final String LOCK_ROOM_STOCK_PREFIX = "lock:room_stock:";
    private static final String ORDER_CREATE_STREAM_KEY = "order:create:success";
    private static final String ORDER_CANCELLED_STREAM_KEY = "order:cancelled";

    @Override
    @Transactional
    public Result<OrderSubmitVO> submitOrder(OrderSubmitRequest request, HttpServletRequest httpServletRequest) {
        // 1. 参数校验 (您的代码已很完善，此处省略)
        validateRequest(request);
        Integer userId = BaseContext.getCurrentId(); // 假设从 BaseContext 获取

        // 2. 获取预订日期列表
        List<LocalDate> bookingDates = new ArrayList<>();
        LocalDate currentDate = request.getDateFrom(); // 从入住日期开始
        // 循环条件：当前日期在离店日期之前
        while (currentDate.isBefore(request.getDateTo())) {
            bookingDates.add(currentDate); // 将当前日期加入列表
            currentDate = currentDate.plusDays(1); // 将当前日期增加一天，为下一次循环做准备
        }
        if (bookingDates.isEmpty()) {
            throw new BusinessException("入住天数必须大于0");
        }

        // 3. 获取分布式锁
        // 对 "房型+入住第一天" 加锁，简单起见，实际可考虑更细粒度锁
        RLock lock = redissonClient.getLock(LOCK_ROOM_STOCK_PREFIX + request.getRoomTypeId() + ":" + request.getDateFrom());

        try {
            boolean isLockAcquired = lock.tryLock(10, -1, TimeUnit.SECONDS); // 等待10秒
            if (!isLockAcquired) {
                return Result.error("系统繁忙，请稍后重试");
            }

            // --- 进入临界区 ---

            // 4. 检查并锁定库存 (在锁内执行)
            for (LocalDate date : bookingDates) {
                int affectedRows = roomStockMapper.deductStock(Long.valueOf(request.getRoomTypeId()), date);
                if (affectedRows == 0) {
                    // 如果任意一天扣减失败，必须抛出异常让整个事务回滚
                    throw new BusinessException(date.toString() + " 当天房型已售罄");
                }
            }

            // 5. 价格计算 (您的代码逻辑)
            BigDecimal totalAmount = calculateTotalAmount(Long.valueOf(request.getRoomTypeId()), bookingDates.size());

            // 6. 创建订单记录
            Order order = buildOrder(request, userId, totalAmount);
            orderMapper.insert(order);
            if (order.getId() == null) {
                throw new BusinessException("订单创建失败，请重试");
            }

            // 7. 发送消息到 Redis Stream
            // 这个操作会在事务成功提交后执行
            publishOrderCreationMessage(order);

            // 8. 构建返回VO
            OrderSubmitVO vo = buildOrderSubmitVO(order, request);
            return Result.success("订单创建成功，请尽快支付", vo);

            // --- 临界区结束 ---

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("系统异常，订单创建中断");
        } finally {
            // 9. 释放锁
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
    private void validateRequest(OrderSubmitRequest request) {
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
        // 简单的手机号格式校验（11位数字）
        if (!request.getUserPhone().matches("\\d{11}")) {
            throw new BusinessException("请输入有效的手机号码");
        }
        if (request.getDateFrom().isBefore(LocalDate.now())) {
            throw new BusinessException("入住日期不能早于今天");
        }

    }
    private BigDecimal calculateTotalAmount(Long roomTypeId, long days){
        BigDecimal pricePerNight = roomTypeMapper.selectPriceById(Math.toIntExact(roomTypeId));
        if (pricePerNight == null) {
            throw new BusinessException("房型价格不存在");
        }
        if (days <= 0) {
            throw new BusinessException("入住天数必须大于0");
        }
        BigDecimal totalAmount = pricePerNight.multiply(BigDecimal.valueOf(days));
        return totalAmount;
    }
    private Order buildOrder(OrderSubmitRequest request, Integer userId, BigDecimal totalAmount){
        return Order.builder()
                .userId(userId)
                .userName(request.getUserName())
                .userPhone(request.getUserPhone())
                .hotelId(request.getHotelId())
                .roomTypeId(request.getRoomTypeId())
                .status(Order.OrderStatus.PENDING_PAYMENT) // 建议使用枚举
                .amount(totalAmount)
                .dateFrom(request.getDateFrom())
                .dateTo(request.getDateTo())
                .createdAt(LocalDateTime.now())
                .build();
    }
    /**
     * 构建并返回给前端的订单提交成功视图对象 (OrderSubmitVO)
     * @param order   刚刚插入数据库并返回了自增ID的Order实体对象
     * @param request 原始的订单提交请求DTO，其中包含了一些ID信息
     * @return 组装好的 OrderSubmitVO 对象
     */
    private OrderSubmitVO buildOrderSubmitVO(Order order, OrderSubmitRequest request) {
        // 1. 查询关联的名称信息
        // 在之前的逻辑中，可能已经查询过，但为了方法独立性，可以再次查询
        // 如果注重性能，可以将之前查询的结果作为参数传入

        // 查询酒店名称
        Hotel hotel = hotelMapper.findById(request.getHotelId());
        if (hotel == null || hotel.getName() == null) {
            // 在核心流程后，这些数据理应存在，如果不存在说明有数据不一致问题
            // 记录日志并抛出内部异常是合理的
            log.error("构建订单VO失败：无法找到ID为 {} 的酒店信息", request.getHotelId());
            throw new BusinessException("系统内部错误，无法获取酒店信息");
        }
        String hotelName = hotel.getName();

        // 查询房型名称
        String roomTypeName = roomTypeMapper.selectNameById(request.getRoomTypeId());
        if (roomTypeName == null) {
            log.error("构建订单VO失败：无法找到ID为 {} 的房型信息", request.getRoomTypeId());
            throw new BusinessException("系统内部错误，无法获取房型信息");
        }

        // 2. 使用 Builder 模式构建 VO 对象
        return OrderSubmitVO.builder()
                .orderId(order.getId())             // 关键信息：新生成的订单ID
                .amount(order.getAmount())          // 订单总金额，从order对象获取更可靠
                .hotelName(hotelName)               // 酒店名称
                .roomTypeName(roomTypeName)         // 房型名称
                .dateFrom(request.getDateFrom())    // 入住日期，从request获取
                .dateTo(request.getDateTo())        // 离店日期，从request获取
                .build();
    }

    /**
     * 发布订单创建成功的消息到 Redis Stream
     * @param order
     */
    private void publishOrderCreationMessage(Order order) {
        try {
            Map<String, String> message = new HashMap<>();
            message.put("orderId", order.getId().toString());
            message.put("userId", order.getUserId().toString());
            message.put("createdAt", String.valueOf(System.currentTimeMillis()));
            // 可加入支付超时时间等业务字段
            message.put("paymentTimeoutMinutes", "15");

            stringRedisTemplate.opsForStream().add(ORDER_CREATE_STREAM_KEY, message);
        } catch (Exception e) {
            // 消息发送失败，需要有补偿机制，例如记录日志，由定时任务扫描重发
            // 注意：由于在事务内，如果配置了事务同步，此处的异常可能不会触发，
            // 但如果未配置或发送失败，需要记录
            log.error("发送订单创建消息到Stream失败, orderId: {}", order.getId(), e);
        }
    }
//    @Override
//    @Transactional
//    public Result<OrderSubmitVO> submitOrder(OrderSubmitRequest request,HttpServletRequest httpServletRequest) {
//        // 1. 基础参数校验（无注解方式）
//        if (request.getHotelId() == null) {
//            throw new BusinessException("酒店ID不能为空");
//        }
//        if (request.getRoomTypeId() == null) {
//            throw new BusinessException("房型ID不能为空");
//        }
//        if (request.getUserName() == null || request.getUserName().trim().isEmpty()) {
//            throw new BusinessException("住客姓名不能为空");
//        }
//        if (request.getUserPhone() == null || request.getUserPhone().trim().isEmpty()) {
//            throw new BusinessException("联系电话不能为空");
//        }
//        if (request.getDateFrom() == null || request.getDateTo() == null) {
//            throw new BusinessException("入住和离店日期不能为空");
//        }
//        if (request.getDateTo().isBefore(request.getDateFrom()) || request.getDateTo().isEqual(request.getDateFrom())) {
//            throw new BusinessException("离店日期必须晚于入住日期");
//        }
//
//        Integer userId = (Integer) httpServletRequest.getAttribute("userId");
//
//        // 3. 库存检查：查询指定日期范围内已预订的房间数量
//        long bookedCount = orderMapper.countBookedRooms(
//                request.getRoomTypeId(),
//                request.getDateFrom(),
//                request.getDateTo()
//        );
//        // 查询该房型的总房间数
//        long totalRooms = roomMapper.countByRoomTypeId(request.getRoomTypeId());
//        if (totalRooms == 0) {
//            throw new BusinessException("该房型不存在");
//        }
//        if (bookedCount >= totalRooms) {
//            throw new BusinessException("您所选的日期范围内，该房型已被订完");
//        }
//
//        // 4. 价格计算
//        BigDecimal pricePerNight = roomTypeMapper.selectPriceById(request.getRoomTypeId());
//        if (pricePerNight == null) {
//            throw new BusinessException("房型价格不存在");
//        }
//        // 计算入住天数（离店-入住）
//        long days = ChronoUnit.DAYS.between(request.getDateFrom(), request.getDateTo());
//        if (days <= 0) {
//            throw new BusinessException("入住天数必须大于0");
//        }
//        BigDecimal totalAmount = pricePerNight.multiply(BigDecimal.valueOf(days));
//
//        // 5. 查询酒店和房型名称（用于返回VO）
//        Hotel hotel = hotelMapper.findById(request.getHotelId());
//        String hotelName = hotel.getName();
//        if (hotelName == null) {
//            throw new BusinessException("酒店不存在");
//        }
//        String roomTypeName = roomTypeMapper.selectNameById(request.getRoomTypeId());
//        if (roomTypeName == null) {
//            throw new BusinessException("房型名称不存在");
//        }
//
//        // 6. 创建订单记录
//        Order order = new Order();
//        order.setUserId(userId);
//        order.setUserName(request.getUserName());
//        order.setUserPhone(request.getUserPhone());
//        order.setHotelId(request.getHotelId());
//        order.setRoomTypeId(request.getRoomTypeId());
//        order.setStatus(Order.OrderStatus.PENDING_PAYMENT); // 状态设为待支付
//        order.setAmount(totalAmount);
//        order.setDateFrom(request.getDateFrom());
//        order.setDateTo(request.getDateTo());
//        order.setCreatedAt(LocalDateTime.now()); // 设置创建时间
//
//        // 插入订单
//        orderMapper.insert(order);
//        if (order.getId() == null) {
//            throw new BusinessException("订单创建失败，请重试");
//        }
//
//        // 7. 构建返回VO
//        OrderSubmitVO vo = OrderSubmitVO.builder()
//                .orderId(order.getId())
//                .amount(totalAmount)
//                .hotelName(hotelName)
//                .roomTypeName(roomTypeName)
//                .dateFrom(request.getDateFrom())
//                .dateTo(request.getDateTo())
//                .build();
//
//        return Result.success("订单创建成功，请尽快支付", vo);
//    }

    @Override
    @Transactional
    public Result<OrderPayVO> payOrder(Integer orderId, HttpServletRequest httpServletRequest) {
        // 从SecurityContext或Token中获取当前登录的用户ID
        String currentUserIdStr = (String) httpServletRequest.getAttribute("userId");
        // 如果后续需要 Integer，再手动转换
        Integer userId = Integer.parseInt(currentUserIdStr);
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
        releaseStockForOrder(Long.valueOf(orderId));
        return Result.success("订单取消成功");
    }

    @Override
    @Transactional
    public void cancelOrderIfPending(Long orderId) {
        // 1. 查询订单
        Order order = orderMapper.findOrderById(Math.toIntExact(orderId)); // 假设有这个方法
        if (order == null) {
            log.warn("尝试取消一个不存在的订单, orderId: {}", orderId);
            return;
        }

        // 2. 检查订单状态，保证幂等性
        // 只有 "待支付" 状态的订单才能被超时取消
        if (!Order.OrderStatus.PENDING_PAYMENT.equals(order.getStatus())) {
            log.info("订单(ID:{})状态为{}，无需处理超时取消", orderId, order.getStatus());
            return;
        }

        // 3. 更新订单状态为 "已取消"
        orderMapper.updateOrderStatus(Math.toIntExact(orderId), Order.OrderStatus.CANCELLED.toString());
        log.info("订单(ID:{})因支付超时已被取消", orderId);

        // 4. 发送【订单已取消】消息到新的Stream，触发库存释放
        try {
            Map<String, String> message = new HashMap<>();
            message.put("orderId", order.getId().toString());
            stringRedisTemplate.opsForStream().add(ORDER_CANCELLED_STREAM_KEY, message);
        } catch (Exception e) {
            log.error("发送订单取消消息到Stream失败, orderId: {}", orderId, e);
            // 需要补偿机制
        }
    }

    @Override
    public void releaseStockForOrder(Long orderId) {
        Order order = orderMapper.findOrderById(Math.toIntExact(orderId));
        if (order == null) { return; }

        List<LocalDate> bookingDates = new ArrayList<>();
        LocalDate startDate = order.getDateFrom();
        LocalDate endDate = order.getDateTo();

        // 循环从startDate开始，每天加1天，直到等于endDate - 1
        for (LocalDate date = startDate; date.isBefore(endDate); date = date.plusDays(1)) {
            bookingDates.add(date);
        }

        // 同样需要获取分布式锁来保证还库存操作的原子性
        RLock lock = redissonClient.getLock(LOCK_ROOM_STOCK_PREFIX + order.getRoomTypeId() + ":" + order.getDateFrom());
        try {
            boolean isLockAcquired = lock.tryLock(10, -1, TimeUnit.SECONDS);
            if (!isLockAcquired) {
                log.warn("释放库存时获取锁失败, orderId: {}", orderId);
                throw new BusinessException("系统繁忙，释放库存失败");
            }

            // 归还每一天的库存
            for (LocalDate date : bookingDates) {
                // roomStockMapper 中需要增加一个 releaseStock 方法
                roomStockMapper.releaseStock(order.getRoomTypeId(), date, 1); // 假设一次预订1间
            }
            log.info("订单(ID:{})的库存已成功释放", orderId);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}