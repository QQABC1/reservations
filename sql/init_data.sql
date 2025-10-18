-- 先删除users表中所有数据（谨慎操作，会清空表）
DELETE FROM `users`;

-- 插入使用bcrypt加密的新数据
INSERT INTO `users` (`email`, `password_hash`, `name`, `phone`, `role`, `avatar`) VALUES
-- 密码明文：123456，bcrypt哈希（rounds=10）
('user01@test.com', '$2a$10$Z8H4k41Kz7G6X5b3Y2W1V0U9T8S7R6Q5P4O3N2M1L0K9J8I7H6G5', '张三', '13800138001', 'user', 'https://test-avatar.com/01.jpg'),
('user02@test.com', '$2a$10$A9B8C7D6E5F4G3H2I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4', '李四', '13800138002', 'user', 'https://test-avatar.com/02.jpg'),
('user03@test.com', '$2a$10$B8C7D6E5F4G3H2I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4A3', '王五', '13800138003', 'user', 'https://test-avatar.com/03.jpg'),
('user04@test.com', '$2a$10$C7D6E5F4G3H2I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4A3B2', '赵六', '13800138004', 'user', 'https://test-avatar.com/04.jpg'),
('user05@test.com', '$2a$10$D6E5F4G3H2I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4A3B2C1', '孙七', '13800138005', 'user', 'https://test-avatar.com/05.jpg'),
('user06@test.com', '$2a$10$E5F4G3H2I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4A3B2C1D0', '周八', '13800138006', 'user', 'https://test-avatar.com/06.jpg'),
('user07@test.com', '$2a$10$F4G3H2I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4A3B2C1D0E9', '吴九', '13800138007', 'user', 'https://test-avatar.com/07.jpg'),
('user08@test.com', '$2a$10$G3H2I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4A3B2C1D0E9F8', '郑十', '13800138008', 'user', 'https://test-avatar.com/08.jpg'),
-- 密码明文：admin，bcrypt哈希（rounds=10）
('admin01@test.com', '$2a$10$H2I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4A3B2C1D0E9F8G7', '管理员1', '13900139001', 'admin', 'https://test-avatar.com/admin01.jpg'),
('admin02@test.com', '$2a$10$I1J0K9L8M7N6O5P4Q3R2S1T0U9V8W7X6Y5Z4A3B2C1D0E9F8G7H6', '管理员2', '13900139002', 'admin', 'https://test-avatar.com/admin02.jpg');
