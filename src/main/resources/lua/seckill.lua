-- KEYS[1]: 库存的Key (e.g., seckill:coupon:101:stock)
-- KEYS[2]: 成功用户Set的Key (e.g., seckill:coupon:101:users)
-- ARGV[1]: 当前请求的用户ID (e.g., 12345)

-- 1. 检查用户是否重复抢购
if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then
    return 0 -- 0: 重复抢购
end

-- 2. 检查库存是否充足
local stock = tonumber(redis.call('GET', KEYS[1]))
if not stock or stock <= 0 then
    return -1 -- -1: 库存不足
end

-- 3. 扣减库存
redis.call('DECR', KEYS[1])

-- 4. 将用户ID加入成功名单
redis.call('SADD', KEYS[2], ARGV[1])

return 1 -- 1: 抢购成功