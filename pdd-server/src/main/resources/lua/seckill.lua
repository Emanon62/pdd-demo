-- 秒杀下单 Lua：原子完成「库存校验 + 一人一单 + 预扣库存」
-- ARGV[1] = seckillId, ARGV[2] = userId, ARGV[3] = quantity
local seckillId = ARGV[1]
local userId    = ARGV[2]
local quantity  = tonumber(ARGV[3]) or 1

local stockKey = "flash:stock:" .. seckillId
local orderKey = "flash:order:" .. seckillId

-- 1. 校验库存（key 不存在或剩余库存不足以满足本次购买数量，都视为无库存）
local stock = tonumber(redis.call("GET", stockKey))
if not stock or stock < quantity then
    return 1
end

-- 2. 一人一单（已下单用户直接拦截）
if redis.call("SISMEMBER", orderKey, userId) == 1 then
    return 2
end

-- 3. 预扣 Redis 库存 + 标记用户已下单
redis.call("INCRBY", stockKey, -quantity)
redis.call("SADD", orderKey, userId)

return 0
