package com.pdd.service.Impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.pdd.constant.RedisConstants;
import com.pdd.context.BaseContext;
import com.pdd.dto.OrderDTO;
import com.pdd.entity.CartItem;
import com.pdd.entity.Order;
import com.pdd.entity.OrderItem;
import com.pdd.entity.UserAddress;
import com.pdd.mapper.AddressMapper;
import com.pdd.mapper.OrderItemMapper;
import com.pdd.mapper.OrderUserMapper;
import com.pdd.mapper.ProductMapper;
import com.pdd.mapper.SeckillUserMapper;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.OrderUserService;
import com.pdd.utils.CartJsonUtil;
import com.pdd.vo.OrderCreateVO;
import com.pdd.vo.OrderDetailVO;
import com.pdd.vo.OrderItemVO;
import com.pdd.vo.OrderVO;
import com.pdd.vo.UserAddressVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrderUserServiceImpl implements OrderUserService {

    @Resource
    private OrderUserMapper orderUserMapper;

    @Resource
    private OrderItemMapper orderItemMapper;

    @Resource
    private AddressMapper addressMapper;

    @Resource
    private ProductMapper productMapper;

    @Resource
    private SeckillUserMapper seckillUserMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 购物车结算创建订单
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<OrderCreateVO> createOrder(OrderDTO orderDTO) {
        Long userId = BaseContext.getCurrentId();

        // 1. 校验收货地址
        if (orderDTO.getAddressId() == null) {
            return Result.error(ResultCode.BAD_REQUEST, "收货地址不能为空");
        }
        UserAddress address = addressMapper.selectById(orderDTO.getAddressId());
        if (address == null || !userId.equals(address.getUserId())) {
            return Result.error(ResultCode.NOT_FOUND, "收货地址不存在");
        }

        // 2. 校验备注长度
        if (orderDTO.getRemark() != null && orderDTO.getRemark().length() > 200) {
            return Result.error(ResultCode.BAD_REQUEST, "备注不能超过200字");
        }

        // 3. 取购物车勾选的商品
        String cartKey = String.format(RedisConstants.CART_KEY, userId);
        String selectedKey = String.format(RedisConstants.CART_SELECTED_KEY, userId);
        Set<String> selectedIds = stringRedisTemplate.opsForSet().members(selectedKey);
        if (selectedIds == null || selectedIds.isEmpty()) {
            return Result.error(ResultCode.BAD_REQUEST, "请先勾选要结算的商品");
        }

        // 4. 取出勾选条目并计算总金额
        List<CartItem> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;// 订单总金额
        for (String productId : selectedIds) {
            String json = (String) stringRedisTemplate.opsForHash().get(cartKey, productId);
            if (json == null) {
                continue;
            }
            CartItem item = CartJsonUtil.parse(json);
            if (item == null) {
                continue;
            }
            items.add(item);
            totalAmount = totalAmount.add(item.getTotalPrice());
        }
        if (items.isEmpty()) {
            return Result.error(ResultCode.BAD_REQUEST, "请先勾选要结算的商品");
        }

        // 5. 生成雪花订单号
        String orderNo = String.valueOf(IdUtil.getSnowflakeNextId());

        // 6. 地址快照（JSON）
        String addressSnapshot = JSONUtil.toJsonStr(address);

        // 7. 构建并插入订单
        LocalDateTime now = LocalDateTime.now();
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setAddressId(address.getId());
        order.setAddressSnapshot(addressSnapshot);
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setSeckillId(0L);//***
        order.setStatus(0);
        order.setRemark(orderDTO.getRemark());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        orderUserMapper.insert(order);

        // 8. 插入订单明细，同时扣减库存、累加销量
        for (CartItem item : items) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setOrderNo(orderNo);
            orderItem.setProductId(item.getProductId());
            orderItem.setProductName(item.getProductName());
            orderItem.setProductImage(item.getMainImage());
            orderItem.setPrice(item.getPrice());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setTotalAmount(item.getTotalPrice());
            orderItem.setIsFlashSale(0);
            orderItem.setCreateTime(now);
            orderItemMapper.insert(orderItem);

            // 销量增加、库存减少；影响行数为0表示库存不足，抛异常回滚整个下单流程
            int rows = productMapper.increaseSalesAndDecreaseStock(item.getProductId(), item.getQuantity());
            if (rows == 0) {
                throw new RuntimeException("商品「" + item.getProductName() + "」库存不足");
            }

            // 事务提交后再删除商品详情缓存，让下次读详情回源DB，避免展示旧库存/销量
            String detailKey = String.format(RedisConstants.PRODUCT_DETAIL_KEY, item.getProductId());
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    stringRedisTemplate.delete(detailKey);
                }
            });
        }

        // 9. 移除已下单商品（购物车 Hash + 勾选 Set）
        for (String productId : selectedIds) {
            stringRedisTemplate.opsForHash().delete(cartKey, productId);
        }
        stringRedisTemplate.delete(selectedKey);

        log.info("订单创建成功: userId={}, orderNo={}, payAmount={}", userId, orderNo, totalAmount);

        // 10. 返回
        OrderCreateVO vo = OrderCreateVO.builder()
                .orderId(order.getId())
                .orderNo(orderNo)
                .payAmount(totalAmount)
                .status(order.getStatus())
                .build();
        Result<OrderCreateVO> result = Result.okWithMessage("订单创建成功");
        result.setData(vo);
        return result;
    }
    /**
     * 分页查询我的订单（按状态筛选）
     */
    @Override
    public Result<PageResult<OrderVO>> listOrders(Integer status, Integer page, Integer size) {
        Long userId = BaseContext.getCurrentId();//获取当前用户ID

        // 1. 计算偏移量，查询订单总数 + 当前页数据
        int offset = (page - 1) * size;
        long total = orderUserMapper.countPage(userId, status);
        List<Order> orders = orderUserMapper.selectPage(userId, status, offset, size);

        // 2. 收集本页订单的 orderId
        List<Long> orderIds = new ArrayList<>();
        for (Order order : orders) {
            orderIds.add(order.getId());
        }

        // 3. 批量查询订单明细，按 orderId 分组
        Map<Long, List<OrderItemVO>> itemMap = new HashMap<>();
        if (!orderIds.isEmpty()) {
            List<OrderItem> items = orderItemMapper.selectByOrderIds(orderIds);
            for (OrderItem item : items) {
                Long orderId = item.getOrderId();
                // 该订单还没有明细列表时，先建一个空的
                if (!itemMap.containsKey(orderId)) {
                    itemMap.put(orderId, new ArrayList<>());
                }
                itemMap.get(orderId).add(toItemVO(item));
            }
        }

        // 4. 组装 OrderVO（订单 + 明细）
        List<OrderVO> records = new ArrayList<>();
        for (Order order : orders) {
            OrderVO vo = new OrderVO();
            vo.setId(order.getId());
            vo.setOrderNo(order.getOrderNo());
            vo.setTotalAmount(order.getTotalAmount());
            vo.setPayAmount(order.getPayAmount());
            vo.setSeckillId(order.getSeckillId());
            vo.setStatus(order.getStatus());
            vo.setRemark(order.getRemark());
            vo.setCreateTime(order.getCreateTime());
            // 该订单没有明细时给空列表
            List<OrderItemVO> items = itemMap.get(order.getId());
            vo.setItems(items != null ? items : new ArrayList<>());
            records.add(vo);
        }

        // 5. 组装分页结果
        int pages = (int) Math.ceil((double) total / size);
        PageResult<OrderVO> pageResult = new PageResult<>(total, pages, page, size, records);
        return Result.ok(pageResult);
    }
    /**
     * 模拟订单支付
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> payOrder(Long orderId) {
        Long userId = BaseContext.getCurrentId();

        // 1. 查询订单是否存在
        Order order = orderUserMapper.selectById(orderId);
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        // 2. 校验订单归属
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("您无权支付该订单");
        }
        // 3. 原子支付：仅待付款(0)订单可更新为已付款(1)，影响行数为0表示状态已变化
        LocalDateTime now = LocalDateTime.now();
        int rows = orderUserMapper.pay(orderId, now, now);
        if (rows == 0) {
            throw new RuntimeException("订单状态异常,无法支付");
        }
        return Result.okWithMessage("订单支付成功");
    }
    /**
     * 手动取消未付款订单
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancelOrder(Long orderId) {
        Long userId = BaseContext.getCurrentId();

        // 1. 查询订单是否存在
        Order order = orderUserMapper.selectById(orderId);
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        // 2. 校验订单归属
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("您无权取消该订单");
        }
        // 3. 原子取消：仅待付款(0)订单可更新为已取消(3)，影响行数为0表示状态已变化
        LocalDateTime now = LocalDateTime.now();
        int rows = orderUserMapper.cancel(orderId, now, now);
        if (rows == 0) {
            throw new RuntimeException("订单状态异常,无法取消");
        }

        // 4. 回补库存、减少销量，并在事务提交后删除商品详情缓存
        List<OrderItem> items = orderItemMapper.selectByOrderIds(List.of(orderId));
        for (OrderItem item : items) {
            boolean isFlashSale = item.getIsFlashSale() != null && item.getIsFlashSale() == 1;
            if (isFlashSale) {
                // 秒杀订单：回补秒杀库存（flash_sale.flash_stock），不碰普通商品库存
                Long seckillId = order.getSeckillId();
                int quantity = item.getQuantity();
                seckillUserMapper.increaseStock(seckillId, quantity);

                // 事务提交后同步回补 Redis 秒杀库存，并释放「一人一单」标记，让用户取消后可重新下单
                String stockKey = String.format(RedisConstants.FLASH_STOCK_KEY, seckillId);
                String orderKey = String.format(RedisConstants.FLASH_ORDER_KEY, seckillId);
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(stockKey))) {
                            stringRedisTemplate.opsForValue().increment(stockKey, quantity);
                        }
                        stringRedisTemplate.opsForSet().remove(orderKey, userId.toString());
                    }
                });
            } else {
                // 普通订单：回补商品库存、减少销量
                productMapper.decreaseSalesAndIncreaseStock(item.getProductId(), item.getQuantity());

                String detailKey = String.format(RedisConstants.PRODUCT_DETAIL_KEY, item.getProductId());
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        stringRedisTemplate.delete(detailKey);
                    }
                });
            }
        }

        return Result.okWithMessage("订单取消成功");
    }

    /**
     * 确认收货
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirmOrder(Long orderId) {
        Long userId = BaseContext.getCurrentId();

        // 1. 查询订单是否存在
        Order order = orderUserMapper.selectById(orderId);
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        // 2. 校验订单归属
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("您无权操作该订单");
        }
        // 3. 原子确认收货：仅已付款(1)订单可更新为已完成(2)
        LocalDateTime now = LocalDateTime.now();
        int rows = orderUserMapper.confirm(orderId, now, now);
        if (rows == 0) {
            throw new RuntimeException("订单状态异常,无法确认收货");
        }
        return Result.okWithMessage("已确认收货");
    }

    /**
     * 查询订单详情
     */
    @Override
    public Result<OrderDetailVO> getOrderDetail(Long orderId) {
        Long userId = BaseContext.getCurrentId();

        // 1. 查询订单
        Order order = orderUserMapper.selectById(orderId);
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        // 2. 校验订单归属
        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("您无权查看该订单");
        }

        // 3. 查询订单明细
        List<OrderItem> items = orderItemMapper.selectByOrderIds(List.of(orderId));

        // 4. 组装详情 VO
        OrderDetailVO vo = new OrderDetailVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setAddressSnapshot(parseAddressSnapshot(order.getAddressSnapshot()));
        vo.setTotalAmount(order.getTotalAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setSeckillId(order.getSeckillId());
        vo.setStatus(order.getStatus());
        vo.setPaymentTime(order.getPaymentTime());
        vo.setCompleteTime(order.getCompleteTime());
        vo.setCancelTime(order.getCancelTime());
        vo.setCancelReason(order.getCancelReason());
        vo.setRemark(order.getRemark());
        vo.setItems(items.stream().map(this::toItemVO).collect(Collectors.toList()));
        vo.setCreateTime(order.getCreateTime());
        vo.setUpdateTime(order.getUpdateTime());

        return Result.ok(vo);
    }

    /**
     * 解析地址快照 JSON，解析失败或为空返回 null
     */
    private UserAddressVO parseAddressSnapshot(String json) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            return JSONUtil.toBean(json, UserAddressVO.class);
        } catch (Exception e) {
            log.warn("地址快照解析失败: {}", json, e);
            return null;
        }
    }

    /**
     * OrderItem 实体 → OrderItemVO
     */
    private OrderItemVO toItemVO(OrderItem item) {
        OrderItemVO vo = new OrderItemVO();
        vo.setId(item.getId());
        vo.setProductId(item.getProductId());
        vo.setProductName(item.getProductName());
        vo.setProductImage(item.getProductImage());
        vo.setPrice(item.getPrice());
        vo.setQuantity(item.getQuantity());
        vo.setTotalAmount(item.getTotalAmount());
        vo.setIsFlashSale(item.getIsFlashSale());
        return vo;
    }
}
