package com.pdd.service.Impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pdd.config.SeckillMqConfig;
import com.pdd.constant.RedisConstants;
import com.pdd.context.BaseContext;
import com.pdd.dto.SeckillDTO;
import com.pdd.entity.Order;
import com.pdd.entity.OrderItem;
import com.pdd.entity.SeckillMessage;
import com.pdd.entity.UserAddress;
import com.pdd.mapper.AddressMapper;
import com.pdd.mapper.OrderItemMapper;
import com.pdd.mapper.OrderUserMapper;
import com.pdd.mapper.SeckillUserMapper;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.SeckillUserService;
import com.pdd.vo.SeckillVO;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class SeckillUserServiceImpl implements SeckillUserService {

    @Resource
    private SeckillUserMapper seckillUserMapper;
    @Resource
    private OrderUserMapper orderUserMapper;
    @Resource
    private OrderItemMapper orderItemMapper;
    @Resource
    private AddressMapper addressMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private RabbitTemplate rabbitTemplate;
    @Resource
    private ObjectMapper objectMapper;

    /** 秒杀 Lua 脚本：启动时加载一次，避免每次下单重复读文件 */
    private final DefaultRedisScript<Long> seckillScript = new DefaultRedisScript<>();

    @PostConstruct
    public void initSeckillScript() {
        seckillScript.setLocation(new ClassPathResource("lua/seckill.lua"));
        seckillScript.setResultType(Long.class);
    }

    /**
     * 查询秒杀专区列表：静态元数据直查 DB，剩余库存实时读 Redis
     */
    @Override
    public Result<List<SeckillVO>> getSeckillList() {
        List<SeckillVO> list = seckillUserMapper.selectActiveList();

        LocalDateTime now = LocalDateTime.now();
        // 过滤已结束的活动（end_time <= now），前端只展示未开始/进行中的
        list.removeIf(vo -> vo.getEndTime() == null || !vo.getEndTime().isAfter(now));

        for (SeckillVO vo : list) {
            vo.setRemainingTime(calcRemainingTime(now, vo.getStartTime(), vo.getEndTime()));
            vo.setStockPercent(calcStockPercent(vo));
        }

        return Result.ok(list);
    }

    /**
     * 计算倒计时：未开始返回距开始的秒数，进行中返回距结束的秒数，已结束返回负数
     */
    private long calcRemainingTime(LocalDateTime now, LocalDateTime startTime, LocalDateTime endTime) {
        if (now.isBefore(startTime)) {
            return Duration.between(now, startTime).getSeconds();
        }
        if (now.isBefore(endTime)) {
            return Duration.between(now, endTime).getSeconds();
        }
        return -Duration.between(endTime, now).getSeconds();
    }

    /**
     * 计算库存剩余百分比（剩余库存 / 秒杀库存）
     */
    private int calcStockPercent(SeckillVO vo) {
        Integer flashStock = vo.getFlashStock();
        if (flashStock == null || flashStock <= 0) {
            return 0;
        }

        Integer remaining = getRemainingStock(vo.getId());
        if (remaining == null) {
            remaining = flashStock;
        }

        int percent = (int) Math.round(remaining * 100.0 / flashStock);
        return Math.max(0, Math.min(100, percent));
    }

    /**
     * 从 Redis 读取秒杀剩余库存
     */
    private Integer getRemainingStock(Long flashSaleId) {
        String stockKey = String.format(RedisConstants.FLASH_STOCK_KEY, flashSaleId);
        String value = stringRedisTemplate.opsForValue().get(stockKey);
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            log.warn("秒杀库存缓存值非法: key={}, value={}", stockKey, value);
            return null;
        }
    }

    /**
     * 秒杀下单入口：活动校验 + Lua 原子预扣库存 + 发送 MQ 异步建单
     */
    @Override
    public Result<Void> seckillVoucher(SeckillDTO seckillDTO) {
        Long seckillId = seckillDTO.getFlashSaleId();//秒杀活动id
        Long userId = BaseContext.getCurrentId();//当前用户id
        Integer quantity = seckillDTO.getQuantity();//购买数量
        Long addressId = seckillDTO.getAddressId();//收货地址

        if (seckillId == null) {
            return Result.error(ResultCode.BAD_REQUEST, "秒杀活动ID不能为空");
        }
        if (quantity == null || quantity <= 0) {
            return Result.error(ResultCode.BAD_REQUEST, "购买数量不合法");
        }

        // 1. 读取秒杀活动（Redis 缓存优先，缺失时从 DB 懒加载兜底）
        SeckillVO seckill = getOrCacheSeckill(seckillId);
        if (seckill == null) {
            return Result.error(ResultCode.NOT_FOUND, "秒杀活动不存在");
        }

        // 2. 校验活动时间、状态、限购
        LocalDateTime now = LocalDateTime.now();
        if (seckill.getEndTime().isBefore(now)) {
            return Result.error(ResultCode.SECKILL_EXPIRED);
        }
        if (seckill.getStartTime().isAfter(now)) {
            return Result.error(ResultCode.SECKILL_NOT_STARTED);
        }
        if (seckill.getStatus() != null && seckill.getStatus() != 1) {
            return Result.error(ResultCode.BAD_REQUEST, "秒杀活动已停用");
        }
        if (seckill.getLimitPerUser() != null && quantity > seckill.getLimitPerUser()) {
            return Result.error(ResultCode.BAD_REQUEST, "超出限购数量，每人限买" + seckill.getLimitPerUser() + "件");
        }

        // 3. 执行 Lua：原子校验库存、一人一单、预扣 Redis 库存
        Long code = stringRedisTemplate.execute(seckillScript, Collections.emptyList(),
                seckillId.toString(), userId.toString(), String.valueOf(quantity));
        if (code == null) {
            return Result.error(ResultCode.INTERNAL_ERROR, "秒杀服务繁忙，请稍后再试");
        }
        if (code == 1) {
            return Result.error(ResultCode.SECKILL_OUT_OF_STOCK);
        }
        if (code == 2) {
            return Result.error(ResultCode.Dont_REPEAT_ORDER);
        }

        // 4. 组装消息发送 MQ，异步创建订单
        SeckillMessage msg = new SeckillMessage();
        msg.setMessageId(String.valueOf(IdUtil.getSnowflakeNextId()));//消息id
        msg.setSeckillId(seckillId);
        msg.setUserId(userId);
        msg.setAddressId(addressId);
        msg.setQuantity(quantity);
        // 发送消息到 MQ
        rabbitTemplate.convertAndSend(SeckillMqConfig.SECKILL_EXCHANGE, SeckillMqConfig.SECKILL_ROUTING_KEY, msg);
        return Result.okWithMessage("秒杀排队中,等待结果");
    }

    /**
     * 读取秒杀活动：缓存优先，缓存缺失或损坏时回源 DB 并回填
     */
    private SeckillVO getOrCacheSeckill(Long seckillId) {
        String infoKey = String.format(RedisConstants.FLASH_INFO_KEY, seckillId);
        String json = stringRedisTemplate.opsForValue().get(infoKey);
        if (json != null) {
            try {

                return objectMapper.readValue(json, SeckillVO.class);
            } catch (Exception e) {
                log.warn("秒杀活动缓存解析失败，回源 DB, seckillId={}", seckillId, e);
            }
        }
        SeckillVO vo = seckillUserMapper.selectDetailById(seckillId);
        if (vo == null) {
            return null;
        }
        cacheSeckill(vo);
        return vo;
    }

    /**
     * 回填秒杀活动元数据 + 库存到 Redis（库存用 SETNX，不覆盖已扣减的值）
     */
    private void cacheSeckill(SeckillVO vo) {
        try {
            long ttlSeconds = stockTtlSeconds(vo.getEndTime());
            String infoKey = String.format(RedisConstants.FLASH_INFO_KEY, vo.getId());
            stringRedisTemplate.opsForValue().set(infoKey, objectMapper.writeValueAsString(vo), ttlSeconds, TimeUnit.SECONDS);

            if (vo.getFlashStock() != null) {
                String stockKey = String.format(RedisConstants.FLASH_STOCK_KEY, vo.getId());
                Boolean created = stringRedisTemplate.opsForValue().setIfAbsent(stockKey, String.valueOf(vo.getFlashStock()));
                if (Boolean.TRUE.equals(created)) {
                    stringRedisTemplate.expire(stockKey, ttlSeconds, TimeUnit.SECONDS);
                }
            }
        } catch (Exception e) {
            log.warn("秒杀活动懒加载缓存失败, seckillId={}", vo.getId(), e);
        }
    }

    /**
     * 缓存过期时间：活动结束后再保留 1 天，至少 1 小时
     */
    private long stockTtlSeconds(LocalDateTime endTime) {
        long seconds = Duration.between(LocalDateTime.now(), endTime.plusDays(1)).getSeconds();
        return Math.max(seconds, 3600L);
    }

    /**
     * 创建秒杀订单（MQ 消费者调用，带事务：DB 乐观锁扣真实库存 + 插入订单/明细）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result createVoucherOrderMq(SeckillMessage msg) {
        Long userId = msg.getUserId();
        Long seckillId = msg.getSeckillId();
        Integer quantity = msg.getQuantity();
        Long addressId = msg.getAddressId();

        if (seckillId == null) {
            return Result.error(ResultCode.BAD_REQUEST, "秒杀活动ID不能为空");
        }
        if (quantity == null || quantity <= 0) {
            return Result.error(ResultCode.BAD_REQUEST, "购买数量不合法");
        }

        // 幂等：同一用户在指定秒杀活动已存在订单则不再创建（防 MQ 重复消费）
        // 返回成功，避免消费者误判为失败而回滚 Redis 预扣（回滚会导致库存虚增）
        if (orderUserMapper.selectSeckillById(seckillId, userId) != null) {
            return Result.okWithMessage("已经生成订单");
        }

        // DB 乐观锁扣减真实库存（按购买数量），0 表示库存不足
        int rows = seckillUserMapper.updateStock(seckillId, quantity);
        if (rows == 0) {
            return Result.error(ResultCode.SECKILL_OUT_OF_STOCK);
        }

        // 查询活动详情（JOIN 商品表，用于生成订单快照）
        SeckillVO seckill = seckillUserMapper.selectDetailById(seckillId);
        if (seckill == null || seckill.getFlashPrice() == null) {
            return Result.error(ResultCode.NOT_FOUND, "秒杀活动不存在");
        }

        // 校验收货地址（可为空，为空则不出现在订单地址上）
        UserAddress address = null;
        if (addressId != null) {
            address = addressMapper.selectById(addressId);
            if (address == null || !userId.equals(address.getUserId())) {
                return Result.error(ResultCode.NOT_FOUND, "收货地址不存在");
            }
        }
        // 计算订单金额（秒杀价 * 购买数量）
        BigDecimal payAmount = seckill.getFlashPrice().multiply(BigDecimal.valueOf(quantity));
        String orderNo = String.valueOf(IdUtil.getSnowflakeNextId());
        LocalDateTime now = LocalDateTime.now();

        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setAddressId(addressId);
        order.setAddressSnapshot(address != null ? JSONUtil.toJsonStr(address) : "");
        order.setTotalAmount(payAmount);
        order.setPayAmount(payAmount);
        order.setSeckillId(seckillId);
        order.setStatus(0);
        order.setCreateTime(now);
        order.setUpdateTime(now);
        orderUserMapper.insert(order);

        OrderItem item = new OrderItem();
        item.setOrderId(order.getId());
        item.setOrderNo(orderNo);
        item.setProductId(seckill.getProductId());
        item.setProductName(seckill.getProductName());
        item.setProductImage(seckill.getProductImage());
        item.setPrice(seckill.getFlashPrice());
        item.setQuantity(quantity);
        item.setTotalAmount(payAmount);
        item.setIsFlashSale(1);
        item.setCreateTime(now);
        orderItemMapper.insert(item);

        // 删除商品详情缓存，让下次读详情回源 DB，避免展示旧库存/销量
        String detailKey = String.format(RedisConstants.PRODUCT_DETAIL_KEY, seckill.getProductId());
        stringRedisTemplate.delete(detailKey);

        log.info("MQ秒杀订单创建成功 userId={},orderNo={}", userId, orderNo);
        return Result.okWithMessage("下单成功");
    }
}
