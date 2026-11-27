package com.pdd.mq;

import com.pdd.config.SeckillMqConfig;
import com.pdd.constant.RedisConstants;
import com.pdd.entity.SeckillMessage;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.SeckillUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@Slf4j
@RabbitListener(queues = SeckillMqConfig.SECKILL_QUEUE)//监听秒杀队列
public class SeckillConsumer {

    @Autowired
    private SeckillUserService seckillUserService;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    /**
     * 消费秒杀队列消息
     */
    @RabbitHandler
    public void consume(SeckillMessage message) {
        // 幂等：同一消息只处理一次，防 MQ 重复投递导致重复下单或重复回滚
        if (!markConsumed(message)) {
            log.warn("秒杀消息重复投递，已忽略: messageId={}", message.getMessageId());
            return;
        }

        try {
            Result result = seckillUserService.createVoucherOrderMq(message);
            // 成功或「已经生成订单」（幂等重复）不回滚；其余失败回滚 Redis 预扣
            if (isFailure(result)) {
                rollback(message);
            }
        } catch (Exception e) {
            rollback(message);
            log.error("秒杀消费异常, messageId={}", message.getMessageId(), e);
        }
    }

    /**
     * 失败才回滚：只要不是成功（code=200）都算失败
     * 注意 ResultCode 里多个枚举值都用了 409，不能用具体枚举 code 区分，
     * 幂等重复下单已在 createVoucherOrderMq 内返回成功，这里只需判断成功与否。
     */
    private boolean isFailure(Result result) {
        return result == null
                || result.getCode() == null
                || result.getCode() != ResultCode.SUCCESS.getCode();
    }

    /**
     * 用 messageId 做幂等标记，返回 true 表示首次处理
     */
    private boolean markConsumed(SeckillMessage message) {
        // 消息 ID 为空时退化为每次都处理（兼容旧消息）
        if (message.getMessageId() == null) {
            return true; // 无 ID 时退化为每次都处理（兼容旧消息）
        }
        String msgKey = String.format(RedisConstants.FLASH_MSG_KEY, message.getMessageId());
        Boolean first = stringRedisTemplate.opsForValue().setIfAbsent(msgKey, "1", Duration.ofHours(24));
        return Boolean.TRUE.equals(first);
    }

    /**
     * 回滚 Redis 预扣：归还库存、移除已下单标记，允许用户重新抢
     */
    private void rollback(SeckillMessage message) {
        String stockKey = String.format(RedisConstants.FLASH_STOCK_KEY, message.getSeckillId());
        String orderKey = String.format(RedisConstants.FLASH_ORDER_KEY, message.getSeckillId());
        int quantity = message.getQuantity() == null ? 1 : message.getQuantity();
        stringRedisTemplate.opsForValue().increment(stockKey, quantity);
        stringRedisTemplate.opsForSet().remove(orderKey, message.getUserId().toString());
        log.info("秒杀订单创建失败，已回滚 Redis 预扣, seckillId={}, userId={}, quantity={}",
                message.getSeckillId(), message.getUserId(), quantity);
    }
}
