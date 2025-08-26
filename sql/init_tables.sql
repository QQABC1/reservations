-- 创建数据库
CREATE DATABASE IF NOT EXISTS hotel_reservation DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE hotel_reservation;

-- 创建用户表
CREATE TABLE `users` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT '用户自增ID',
  `email` varchar(255) DEFAULT NULL COMMENT '用户邮箱',
  `password_hash` varchar(255) DEFAULT NULL COMMENT '密码哈希',
  `name` varchar(255) NOT NULL COMMENT '用户姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `role` enum('user','admin') NOT NULL DEFAULT 'user' COMMENT '角色',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 创建酒店表
CREATE TABLE `hotels` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT '酒店ID',
  `name` varchar(255) NOT NULL COMMENT '酒店名称',
  `city` varchar(100) NOT NULL COMMENT '城市',
  `address` varchar(500) NOT NULL COMMENT '详细地址',
  `rating` decimal(3,1) DEFAULT NULL COMMENT '评分（1-5分）',
  `price_current` decimal(10,2) NOT NULL COMMENT '当前价格',
  `original_price` decimal(10,2) DEFAULT NULL COMMENT '原价（可为空）',
  `rooms_left` int DEFAULT NULL COMMENT '剩余房间数（可为空表示无限制）',
  `image_url` varchar(500) DEFAULT NULL COMMENT '酒店图片URL',
  `image_url2` varchar(500) DEFAULT NULL COMMENT '酒店图片2 URL',
  `image_url3` varchar(500) DEFAULT NULL COMMENT '酒店图片3 URL',
  `description` varchar(255) DEFAULT NULL COMMENT '亮点描述（逗号分隔）',
  `active` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否上架（1=是，0=否）',
  `tags` varchar(1000) DEFAULT NULL COMMENT '标签（逗号分隔）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_city` (`city`),
  KEY `idx_price` (`price_current`),
  KEY `idx_rating` (`rating`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 插入测试数据 - 用户表
INSERT INTO `users` (`email`, `password_hash`, `name`, `phone`, `role`) VALUES
('admin@hotel.com', 'YWRtaW4xMjM=', '管理员', '13800000000', 'admin'),
('user1@test.com', 'dGVzdDEyMw==', '张三', '13800000001', 'user'),
('user2@test.com', 'dGVzdDEyMw==', '李四', '13800000002', 'user');

-- 插入测试数据 - 酒店表
INSERT INTO `hotels` (`name`, `city`, `address`, `rating`, `price_current`, `original_price`, `rooms_left`, `image_url`, `tags`) VALUES
('海映丽思卡尔顿-101号', '北京', '朝阳区', 4.5, 738.00, NULL, 5, 'https://example.com/images/hotel_101.jpg', '健身房,泳池,含早餐'),
('云端瑞吉酒店-102号', '成都', '高新区', 5.0, 1034.00, 1317.00, NULL, 'https://example.com/images/hotel_102.jpg', '免费WiFi,停车场,含早餐'),
('星光万豪酒店-103号', '上海', '浦东新区', 4.8, 856.00, 1020.00, 8, 'https://example.com/images/hotel_103.jpg', '商务中心,健身房,免费WiFi'),
('水云间精品酒店-104号', '杭州', '西湖区', 4.3, 520.00, NULL, 12, 'https://example.com/images/hotel_104.jpg', '景观房,免费WiFi,含早餐'),
('山城凯悦酒店-105号', '重庆', '渝中区', 4.6, 680.00, 850.00, 3, 'https://example.com/images/hotel_105.jpg', '夜景房,停车场,健身房'),
('花园洲际酒店-106号', '广州', '天河区', 4.9, 1200.00, 1500.00, 6, 'https://example.com/images/hotel_106.jpg', '豪华套房,泳池,Spa,含早餐'),
('古城如家酒店-107号', '西安', '雁塔区', 4.2, 299.00, 399.00, 15, 'https://example.com/images/hotel_107.jpg', '经济实惠,免费WiFi,24小时前台'),
('滨海香格里拉-108号', '青岛', '市南区', 4.7, 980.00, NULL, 4, 'https://example.com/images/hotel_108.jpg', '海景房,泳池,含早餐,Spa'),
('雪域大酒店-109号', '拉萨', '城关区', 4.4, 450.00, 580.00, 7, 'https://example.com/images/hotel_109.jpg', '高原特色,免费WiFi,含早餐'),
('椰风度假村-110号', '三亚', '天涯海角', 4.8, 1580.00, 1980.00, 2, 'https://example.com/images/hotel_110.jpg', '海滩度假,泳池,Spa,含早餐,免费WiFi'),
('商务快捷酒店-111号', '北京', '海淀区', 4.0, 380.00, NULL, 20, 'https://example.com/images/hotel_111.jpg', '商务出行,免费WiFi,24小时前台'),
('温泉养生酒店-112号', '成都', '青城山', 4.5, 750.00, 900.00, 9, 'https://example.com/images/hotel_112.jpg', '温泉,养生,山景房,含早餐');

-- 创建房间类型表
CREATE TABLE `room_types` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT '房型ID',
  `hotel_id` int unsigned NOT NULL COMMENT '所属酒店ID',
  `name` varchar(100) NOT NULL COMMENT '房型名称',
  `description` text COMMENT '房型描述',
  `price` decimal(10,2) NOT NULL COMMENT '房型价格',
  `capacity` int NOT NULL DEFAULT 2 COMMENT '可住人数',
  `amenities` varchar(1000) DEFAULT NULL COMMENT '房间设施（逗号分隔）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_hotel_id` (`hotel_id`),
  CONSTRAINT `fk_room_types_hotel` FOREIGN KEY (`hotel_id`) REFERENCES `hotels` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 创建订单表
CREATE TABLE `orders` (
  `id` int unsigned NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `user_id` int unsigned NOT NULL COMMENT '用户ID',
  `hotel_id` int unsigned NOT NULL COMMENT '酒店ID',
  `room_type_id` int unsigned NOT NULL COMMENT '房型ID',
  `check_in_date` date NOT NULL COMMENT '入住日期',
  `check_out_date` date NOT NULL COMMENT '退房日期',
  `guests` int NOT NULL DEFAULT 1 COMMENT '入住人数',
  `total_price` decimal(10,2) NOT NULL COMMENT '订单总价',
  `status` enum('pending','confirmed','cancelled','completed') NOT NULL DEFAULT 'pending' COMMENT '订单状态',
  `contact_name` varchar(100) NOT NULL COMMENT '联系人姓名',
  `contact_phone` varchar(20) NOT NULL COMMENT '联系人电话',
  `special_requests` text COMMENT '特殊要求',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_hotel_id` (`hotel_id`),
  KEY `idx_status` (`status`),
  KEY `idx_check_in_date` (`check_in_date`),
  CONSTRAINT `fk_orders_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_orders_hotel` FOREIGN KEY (`hotel_id`) REFERENCES `hotels` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_orders_room_type` FOREIGN KEY (`room_type_id`) REFERENCES `room_types` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;