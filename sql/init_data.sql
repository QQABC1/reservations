-- 1. 插入用户数据（忽略重复主键）
INSERT IGNORE INTO `users` (`id`, `email`, `password_hash`, `name`, `phone`, `role`, `avatar`) VALUES
                                                                                                   (1, 'admin@hotel.com', '$2a$10$rOzZJ5ZJ5ZJ5ZJ5ZJ5ZJ5u', '系统管理员', '13800138000', 'admin', 'https://example.com/avatars/admin.jpg'),
                                                                                                   (2, 'user1@email.com', '$2a$10$rOzZJ5ZJ5ZJ5ZJ5ZJ5ZJ5u', '张三', '13900139001', 'user', 'https://example.com/avatars/user1.jpg'),
                                                                                                   (3, 'user2@email.com', '$2a$10$rOzZJ5ZJ5ZJ5ZJ5ZJ5ZJ5u', '李四', '13900139002', 'user', 'https://example.com/avatars/user2.jpg'),
                                                                                                   (4, 'user3@email.com', '$2a$10$rOzZJ5ZJ5ZJ5ZJ5ZJ5ZJ5u', '王五', '13900139003', 'user', 'https://example.com/avatars/user3.jpg'),
                                                                                                   (5, 'user4@email.com', '$2a$10$rOzZJ5ZJ5ZJ5ZJ5ZJ5ZJ5u', '赵六', '13900139004', 'user', 'https://example.com/avatars/user4.jpg');

-- 2. 插入酒店数据（忽略重复主键）
INSERT IGNORE INTO `hotels` (`id`, `name`, `city`, `address`, `rating`, `price_current`, `original_price`, `rooms_left`, `image_url`, `image_url2`, `image_url3`, `tags`, `description`, `longitude`, `latitude`) VALUES
                                                                                                                                                                                                                      (1, '北京王府井希尔顿酒店', '北京', '北京市东城区王府井大街123号', 4.8, 899.00, 1299.00, 15, 'https://example.com/hotels/hilton1.jpg', 'https://example.com/hotels/hilton2.jpg', 'https://example.com/hotels/hilton3.jpg', '五星级,商务,市中心,免费WiFi', '位于王府井商圈，交通便利，设施完善，服务周到', 116.4170000, 39.9170000),
                                                                                                                                                                                                                      (2, '上海外滩威斯汀大酒店', '上海', '上海市黄浦区外滩中路88号', 4.9, 1299.00, 1699.00, 8, 'https://example.com/hotels/westin1.jpg', 'https://example.com/hotels/westin2.jpg', 'https://example.com/hotels/westin3.jpg', '五星级,江景,豪华,泳池', '外滩一线江景，豪华装修，无敌视野', 121.4900000, 31.2390000),
                                                                                                                                                                                                                      (3, '广州花园酒店', '广州', '广州市越秀区环市东路368号', 4.7, 699.00, 899.00, 25, 'https://example.com/hotels/garden1.jpg', 'https://example.com/hotels/garden2.jpg', 'https://example.com/hotels/garden3.jpg', '四星级,商务,地铁周边,餐饮丰富', '老牌五星酒店，地理位置优越，服务专业', 113.2860000, 23.1320000),
                                                                                                                                                                                                                      (4, '深圳威尼斯睿途酒店', '深圳', '深圳市南山区深南大道9028号', 4.6, 799.00, 999.00, 18, 'https://example.com/hotels/venice1.jpg', 'https://example.com/hotels/venice2.jpg', 'https://example.com/hotels/venice3.jpg', '主题酒店,亲子,泳池,免费停车', '威尼斯主题设计，适合家庭出游，娱乐设施齐全', 113.9460000, 22.5400000),
                                                                                                                                                                                                                      (5, '杭州西湖国宾馆', '杭州', '杭州市西湖区杨公堤18号', 4.9, 1599.00, 1999.00, 5, 'https://example.com/hotels/westlake1.jpg', 'https://example.com/hotels/westlake2.jpg', 'https://example.com/hotels/westlake3.jpg', '国宾馆,西湖景区,园林,高端', '西湖景区内，独享园林美景，私密性好', 120.1460000, 30.2470000),
                                                                                                                                                                                                                      (6, '成都宽窄巷子精品酒店', '成都', '成都市青羊区宽窄巷子25号', 4.5, 499.00, 699.00, 12, 'https://example.com/hotels/chengdu1.jpg', 'https://example.com/hotels/chengdu2.jpg', 'https://example.com/hotels/chengdu3.jpg', '精品酒店,特色,景区,文化', '位于宽窄巷子景区，川西民居风格，体验本地文化', 104.0550000, 30.6630000),
                                                                                                                                                                                                                      (7, '西安钟楼饭店', '西安', '西安市碑林区钟楼东南角', 4.4, 459.00, 599.00, 20, 'https://example.com/hotels/xian1.jpg', 'https://example.com/hotels/xian2.jpg', 'https://example.com/hotels/xian3.jpg', '经济型,市中心,交通便利,历史', '钟楼核心位置，交通便利，性价比高', 108.9470000, 34.2610000),
                                                                                                                                                                                                                      (8, '三亚亚龙湾万豪度假酒店', '三亚', '三亚市亚龙湾国家旅游度假区', 4.8, 1899.00, 2399.00, 6, 'https://example.com/hotels/sanya1.jpg', 'https://example.com/hotels/sanya2.jpg', 'https://example.com/hotels/sanya3.jpg', '度假酒店,海滩,泳池,亲子', '一线海景，私人沙滩，完善的度假设施', 109.6360000, 18.2380000);

-- 3. 插入房型数据（忽略重复主键）
INSERT IGNORE INTO `room_types` (`id`, `hotel_id`, `name`, `description`, `price`, `image_url`, `active`) VALUES
                                                                                                              (1, 1, '豪华大床房', '面积45平方米，配备King Size大床，独立卫浴，办公区', 899.00, 'https://example.com/rooms/deluxe1.jpg', 1),
                                                                                                              (2, 1, '行政套房', '面积80平方米，独立客厅，迷你吧，行政酒廊待遇', 1599.00, 'https://example.com/rooms/suite1.jpg', 1),
                                                                                                              (3, 2, '外滩江景房', '面积50平方米，直面外滩江景，落地窗，浴缸', 1299.00, 'https://example.com/rooms/river1.jpg', 1),
                                                                                                              (4, 2, '豪华套房', '面积100平方米，270度江景，双卫生间，厨房', 2599.00, 'https://example.com/rooms/luxury1.jpg', 1),
                                                                                                              (5, 3, '高级双床房', '面积35平方米，两张1.2米单人床，适合商务出行', 699.00, 'https://example.com/rooms/twin1.jpg', 1),
                                                                                                              (6, 4, '威尼斯主题家庭房', '面积60平方米，亲子主题装饰，儿童游乐区', 999.00, 'https://example.com/rooms/family1.jpg', 1),
                                                                                                              (7, 5, '西湖园景别墅', '独立别墅，私人庭院，直面西湖美景', 3599.00, 'https://example.com/rooms/villa1.jpg', 1),
                                                                                                              (8, 6, '川西特色套房', '传统川西民居风格，天井庭院，茶室', 799.00, 'https://example.com/rooms/sichuan1.jpg', 1);

-- 4. 插入房间数据（忽略重复主键）
INSERT IGNORE INTO `rooms` (`id`, `room_type_id`, `room_number`, `status`) VALUES
                                                                               (1, 1, '801', 1),
                                                                               (2, 1, '802', 1),
                                                                               (3, 1, '803', 1),
                                                                               (4, 2, '901', 1),
                                                                               (5, 2, '902', 1),
                                                                               (6, 3, '1201', 1),
                                                                               (7, 3, '1202', 1),
                                                                               (8, 4, '1501', 1),
                                                                               (9, 5, '601', 1),
                                                                               (10, 5, '602', 1),
                                                                               (11, 6, '301', 1),
                                                                               (12, 7, 'Villa01', 1),
                                                                               (13, 8, '201', 1),
                                                                               (14, 8, '202', 1);

-- 5. 插入房型库存数据（忽略重复主键）
INSERT IGNORE INTO `room_stock` (`id`, `room_type_id`, `stock_date`, `total_count`, `available_count`) VALUES
                                                                                                           (1, 1, '2025-12-01', 10, 8),
                                                                                                           (2, 1, '2025-12-02', 10, 10),
                                                                                                           (3, 1, '2025-12-03', 10, 10),
                                                                                                           (4, 2, '2025-12-01', 5, 3),
                                                                                                           (5, 2, '2025-12-02', 5, 5),
                                                                                                           (6, 3, '2025-12-01', 8, 6),
                                                                                                           (7, 3, '2025-12-02', 8, 8),
                                                                                                           (8, 4, '2025-12-01', 3, 1),
                                                                                                           (9, 5, '2025-12-01', 15, 12),
                                                                                                           (10, 6, '2025-12-01', 6, 4),
                                                                                                           (11, 7, '2025-12-01', 2, 1),
                                                                                                           (12, 8, '2025-12-01', 4, 3);

-- 6. 插入订单数据（忽略重复主键）
INSERT IGNORE INTO `orders` (`id`, `user_id`, `user_name`, `user_phone`, `hotel_id`, `room_type_id`, `room_id`, `status`, `amount`, `date_from`, `date_to`, `created_at`) VALUES
                                                                                                                                                                              (1, 2, '张三', '13900139001', 1, 1, 1, 'COMPLETED', 1798.00, '2025-11-20', '2025-11-22', '2025-11-15 14:30:00'),
                                                                                                                                                                              (2, 2, '张三', '13900139001', 2, 3, 6, 'BOOKED', 2598.00, '2025-12-05', '2025-12-07', '2025-11-25 10:15:00'),
                                                                                                                                                                              (3, 3, '李四', '13900139002', 3, 5, 9, 'PENDING_PAYMENT', 1398.00, '2025-12-10', '2025-12-12', '2025-11-28 16:45:00'),
                                                                                                                                                                              (4, 4, '王五', '13900139003', 5, 7, 12, 'CANCELLED', 7198.00, '2025-12-15', '2025-12-17', '2025-11-20 09:20:00'),
                                                                                                                                                                              (5, 2, '张三', '13900139001', 6, 8, 13, 'COMPLETED', 1598.00, '2025-11-18', '2025-11-20', '2025-11-10 11:30:00'),
                                                                                                                                                                              (6, 3, '李四', '13900139002', 4, 6, 11, 'BOOKED', 1998.00, '2025-12-08', '2025-12-10', '2025-11-27 14:20:00');

-- 7. 插入优惠券模板数据（忽略重复主键）
INSERT IGNORE INTO `coupon_template` (`id`, `title`, `discount_amount`, `usage_threshold`, `total_quantity`, `seckill_start_time`, `seckill_end_time`, `valid_days`, `preheat_status`, `cleanup_status`) VALUES
                                                                                                                                                                                                             (201, '新用户专享100元券', 100.00, 500.00, 1000, '2025-11-01 00:00:00', '2025-12-31 23:59:59', 30, 1, 0),
                                                                                                                                                                                                             (202, '双十二特惠50元券', 50.00, 300.00, 500, '2025-12-01 00:00:00', '2025-12-12 23:59:59', 15, 0, 0),
                                                                                                                                                                                                             (203, '春节预订8折券', 200.00, 1000.00, 200, '2025-12-20 00:00:00', '2026-01-20 23:59:59', 60, 0, 0);

-- 8. 插入用户优惠券数据（忽略重复主键）
INSERT IGNORE INTO `user_coupon` (`id`, `user_id`, `coupon_template_id`, `status`, `grab_time`, `used_time`, `expiry_date`) VALUES
                                                                                                                                (1, 2, 201, 1, '2025-11-02 10:30:00', '2025-11-20 14:30:00', '2025-12-02 10:30:00'),
                                                                                                                                (2, 2, 202, 0, '2025-11-28 15:20:00', NULL, '2025-12-13 15:20:00'),
                                                                                                                                (3, 3, 201, 0, '2025-11-03 09:15:00', NULL, '2025-12-03 09:15:00'),
                                                                                                                                (4, 4, 201, 2, '2025-11-01 08:00:00', NULL, '2025-12-01 08:00:00');

-- 9. 插入酒店评价数据（修复无效order_id+忽略重复主键）
-- 原order_id=10001不存在，改成orders表中已有的id=1和id=5
INSERT IGNORE INTO `hotel_review` (`id`, `order_id`, `user_id`, `hotel_id`, `rating`, `content`, `created_at`) VALUES
                                                                                                                   (1, 1, 2, 1, 5, '酒店位置非常好，就在王府井大街，购物吃饭都很方便。房间干净整洁，服务人员态度热情，下次来北京还会选择这里！', '2025-11-23 10:00:00'),
                                                                                                                   (2, 5, 2, 6, 4, '很有特色的酒店，就在宽窄巷子里面，晚上很安静。房间装修很有四川特色，就是隔音稍微差一点。', '2025-11-21 16:30:00'),
                                                                                                                   (3, 1, 2, 1, 5, '第二次入住了，依然很满意。早餐品种丰富，健身房设施齐全，商务出行的好选择。', '2025-11-24 09:15:00');

-- 10. 插入评价图片数据（忽略重复主键）
INSERT IGNORE INTO `review_image` (`id`, `review_id`, `image_url`, `created_at`) VALUES
                                                                                     (1, 1, 'https://example.com/reviews/review1_1.jpg', '2025-11-23 10:00:00'),
                                                                                     (2, 1, 'https://example.com/reviews/review1_2.jpg', '2025-11-23 10:00:00'),
                                                                                     (3, 2, 'https://example.com/reviews/review2_1.jpg', '2025-11-21 16:30:00');