package com.reservation.service.impl;

import com.reservation.dto.request.OrderSubmitRequest;
import com.reservation.entity.Hotel;
import com.reservation.entity.Order;
import com.reservation.entity.Room;
import com.reservation.exception.BusinessException;
import com.reservation.mapper.*;
import com.reservation.utils.BaseContext;
import com.reservation.utils.Result;
import com.reservation.vo.OrderPayVO;
import com.reservation.vo.OrderSubmitVO;
import com.reservation.vo.OrderVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    // --- 1. Mock 所有外部依赖 ---
    @Mock private OrderMapper orderMapper;
    @Mock private RoomMapper roomMapper;
    @Mock private RoomTypesMapper roomTypeMapper;
    @Mock private HotelMapper hotelMapper;
    @Mock private RoomStockMapper roomStockMapper;

    // Redis 相关 Mock
    @Mock private RedissonClient redissonClient;
    @Mock private StringRedisTemplate stringRedisTemplate;
    @Mock private StreamOperations<String, Object, Object> streamOperations;
    @Mock private RLock lock; // 模拟分布式锁对象

    // --- 2. 注入被测 Service ---
    @InjectMocks
    private OrderServiceImpl orderService;

    private MockHttpServletRequest request;

    // --- 3. 测试初始化与清理 ---
    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();

        // 【核心修改】：直接往 BaseContext (ThreadLocal) 里塞数据
        // 模拟当前登录用户 ID 为 1001
        BaseContext.setCurrentId(1001);

        // 模拟 redisTemplate.opsForStream()
        // 使用 lenient() 是为了防止某些不需要发消息的测试用例报错 "UnnecessaryStubbing"
        lenient().when(stringRedisTemplate.opsForStream()).thenReturn(streamOperations);
    }

    @AfterEach
    void tearDown() {
        // 【核心修改】：测试结束后清理 ThreadLocal，防止污染其他测试
        BaseContext.removeCurrentId();
    }

    // ================== 测试用例开始 ==================

    // --- A. 测试 submitOrder (提交订单) ---

    @Test
    @DisplayName("提交订单 - 成功流程")
    void testSubmitOrder_Success() throws InterruptedException {
        // 1. 准备请求数据
        OrderSubmitRequest req = new OrderSubmitRequest();
        req.setHotelId(1);
        req.setRoomTypeId(101);
        req.setUserName("张三");
        req.setUserPhone("13800138000");
        req.setDateFrom(LocalDate.now());
        req.setDateTo(LocalDate.now().plusDays(2)); // 住2晚

        // 2. 模拟 Redisson 锁行为 (获取锁成功)
        when(redissonClient.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(lock.isLocked()).thenReturn(true);              // 模拟锁状态
        when(lock.isHeldByCurrentThread()).thenReturn(true); // 模拟当前线程持有锁

        // 3. 模拟业务依赖
        // 库存：扣减成功，返回 1 行受影响
        when(roomStockMapper.deductStock(anyLong(), any(LocalDate.class))).thenReturn(1);
        // 价格：每晚 200
        when(roomTypeMapper.selectPriceById(101)).thenReturn(new BigDecimal("200.00"));
        // 酒店与房型信息
        Hotel mockHotel = new Hotel();
        mockHotel.setName("测试大酒店");
        when(hotelMapper.findById(1)).thenReturn(mockHotel);
        when(roomTypeMapper.selectNameById(101)).thenReturn("豪华大床房");

        // 4. 模拟数据库插入 (回填 ID)
        doAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(88888L); // 模拟分布式 ID 生成
            return null;
        }).when(orderMapper).insert(any(Order.class));

        // 5. 执行测试
        Result<OrderSubmitVO> result = orderService.submitOrder(req, request);

        // 6. 验证结果
        assertNotNull(result);
        assertEquals(200, result.getCode());
        assertEquals(88888L, result.getData().getOrderId());
        assertEquals(new BigDecimal("400.00"), result.getData().getAmount()); // 200 * 2晚

        // 7. 验证交互
        verify(roomStockMapper, times(2)).deductStock(anyLong(), any(LocalDate.class)); // 验证扣了2次库存(2晚)
        verify(streamOperations).add(eq("order:create:success"), anyMap()); // 验证消息发送
        verify(lock).unlock(); // 验证锁释放
    }

    @Test
    @DisplayName("提交订单 - 失败：库存不足")
    void testSubmitOrder_StockNotEnough() throws InterruptedException {
        // 1. 准备数据
        OrderSubmitRequest req = new OrderSubmitRequest();
        req.setHotelId(1);
        req.setRoomTypeId(101);
        req.setUserName("李四");
        req.setUserPhone("13900139000");
        req.setDateFrom(LocalDate.now());
        req.setDateTo(LocalDate.now().plusDays(1));

        // 2. 模拟锁成功
        when(redissonClient.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(lock.isLocked()).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);

        // 3. 模拟库存扣减失败 (返回 0，表示没库存了)
        when(roomStockMapper.deductStock(anyLong(), any(LocalDate.class))).thenReturn(0);

        // 4. 执行并断言异常
        BusinessException ex = assertThrows(BusinessException.class, () -> {
            orderService.submitOrder(req, request);
        });
        assertTrue(ex.getMessage().contains("已售罄"));

        // 5. 验证回滚逻辑
        verify(orderMapper, never()).insert(any(Order.class)); // 绝不能插入订单
        verify(lock).unlock(); // 即使失败也要释放锁
    }

    // --- B. 测试 payOrder (支付) ---

    @Test
    @DisplayName("支付订单 - 成功流程")
    void testPayOrder_Success() {
        Long orderId = 123L;
        // 模拟 Request 里的 Attribute (对应拦截器放入的值)
        request.setAttribute("userId", "1001");

        // 1. 模拟查询订单
        Order mockOrder = new Order();
        mockOrder.setId(orderId);
        mockOrder.setRoomTypeId(101);
        mockOrder.setStatus(Order.OrderStatus.PENDING_PAYMENT); // 必须是待支付状态
        when(orderMapper.findByIdAndUserId(eq(orderId), eq(1001))).thenReturn(mockOrder);

        // 2. 模拟有可用房间
        Room mockRoom = new Room();
        mockRoom.setId(555);
        when(roomMapper.findAvailableRoomsByRoomTypeId(101)).thenReturn(Collections.singletonList(mockRoom));

        // 3. 模拟状态更新成功
        when(orderMapper.updateOrderStatus(eq(orderId), anyString())).thenReturn(1);

        // 4. 执行
        Result<OrderPayVO> result = orderService.payOrder(orderId, request);

        // 5. 验证
        assertEquals(200, result.getCode());
        assertEquals("已预订", result.getData().getStatus());

        // 验证房间分配逻辑
        verify(roomMapper).assignRoomToOrder(555, orderId);
        verify(roomMapper).updateRoomStatus(555, false);
    }

    // --- C. 测试 cancelOrder (取消) ---

    @Test
    @DisplayName("取消订单 - 成功流程")
    void testCancelOrder_Success() throws InterruptedException {
        Long orderId = 123L;
        Integer userId = 1001; // BaseContext中的用户

        // 1. 模拟订单
        Order mockOrder = new Order();
        mockOrder.setId(orderId);
        mockOrder.setUserId(userId);
        mockOrder.setRoomTypeId(101);
        mockOrder.setDateFrom(LocalDate.now());
        mockOrder.setDateTo(LocalDate.now().plusDays(1)); // 1晚
        when(orderMapper.findOrderById(orderId)).thenReturn(mockOrder);

        // 2. 模拟锁行为 (释放库存需要加锁)
        when(redissonClient.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(lock.isLocked()).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);

        // 3. 执行
        Result<OrderVO> result = orderService.cancelOrder(userId, orderId);

        // 4. 验证
        assertEquals(200, result.getCode());

        // 验证状态更新
        verify(orderMapper).updateOrderStatus(orderId, "CANCELLED");

        // 验证库存释放 (releaseStock 被调用了1次，因为是1晚)
        verify(roomStockMapper, times(1)).releaseStock(eq(101), any(LocalDate.class), eq(1));
    }

    // --- D. 测试 getUserOrders (查询列表) ---

    @Test
    @DisplayName("查询用户订单列表")
    void testGetUserOrders() {
        Integer userId = 1001;
        String status = "BOOKED";

        // 模拟 Mapper 返回空列表
        List<OrderVO> mockList = new ArrayList<>();
        when(orderMapper.findOrdersByUserIdAndStatus(eq(userId), eq(status), anyInt(), anyInt()))
                .thenReturn(mockList);
        when(orderMapper.countOrdersByUserIdAndStatus(userId, status)).thenReturn(0L);

        // 执行
        Result<Map<String, Object>> result = orderService.getUserOrders(userId, status, 1, 10);

        // 验证
        assertEquals(200, result.getCode());
        verify(orderMapper).findOrdersByUserIdAndStatus(eq(userId), eq(status), eq(0), eq(10));
    }
}