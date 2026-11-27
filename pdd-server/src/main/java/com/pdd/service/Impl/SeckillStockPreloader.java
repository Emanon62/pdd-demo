package com.pdd.service.Impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pdd.constant.RedisConstants;
import com.pdd.mapper.SeckillUserMapper;
import com.pdd.vo.SeckillVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀预热：应用启动时把启用中的秒杀活动库存与元数据写入 Redis。
 * 库存用 SETNX，避免重启覆盖已扣减的库存；下单时仍有懒加载兜底。
 * ApplicationRunner：应用启动时执行，确保在应用启动时执行预热逻辑。
 */
@Slf4j
@Component
public class SeckillStockPreloader implements ApplicationRunner {

    @Resource
    private SeckillUserMapper seckillUserMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<SeckillVO> list = seckillUserMapper.selectActiveList();
            for (SeckillVO vo : list) {
                warmUp(vo);
            }
            log.info("秒杀预热完成，共预热 {} 个活动", list.size());
        } catch (Exception e) {
            // 预热失败不阻断启动，下单时会懒加载兜底
            log.warn("秒杀预热失败，下单时将懒加载兜底", e);
        }
    }
    /**
     * 秒杀预热：把启用中的秒杀活动库存与元数据写入 Redis，避免重启覆盖已扣减的库存；下单时仍有懒加载兜底
     */
    private void warmUp(SeckillVO vo) {
        // 已结束的秒杀活动不预热库存
        if (vo.getEndTime().isBefore(LocalDateTime.now())) {
            return;
        }
        String stockKey = String.format(RedisConstants.FLASH_STOCK_KEY, vo.getId());
        String infoKey = String.format(RedisConstants.FLASH_INFO_KEY, vo.getId());

        // 分布式锁：按活动 id 加锁，避免多实例重复预热
        RLock lock = redissonClient.getLock("seckill:preload:lock:" + vo.getId());
        try {
            boolean acquire = lock.tryLock(3, 10, TimeUnit.SECONDS);// 尝试获取锁，最多等待 3 秒，锁持有时间为 10 秒
            if (!acquire) {
                return;
            }
            // 库存用 SETNX，不覆盖运行时已扣减的值
            stringRedisTemplate.opsForValue().setIfAbsent(stockKey, String.valueOf(vo.getFlashStock()));
            long ttlSeconds = stockTtlSeconds(vo.getEndTime());
            stringRedisTemplate.expire(stockKey, ttlSeconds, TimeUnit.SECONDS);

            // 活动元数据存 JSON，下单时按 String 读取
            stringRedisTemplate.opsForValue().set(infoKey, objectMapper.writeValueAsString(vo), ttlSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("预热锁等待中断，活动id:{}", vo.getId());
        } catch (Exception e) {
            log.warn("秒杀活动预热失败，活动id:{}", vo.getId(), e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 库存/元数据缓存过期时间：活动结束后再保留 1 天，至少 1 小时
     */
    private long stockTtlSeconds(LocalDateTime endTime) {
        long seconds = Duration.between(LocalDateTime.now(), endTime.plusDays(1)).getSeconds();
        return Math.max(seconds, 3600L);
    }
}
