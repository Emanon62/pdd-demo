package com.pdd.service.Impl;

import com.pdd.constant.RedisConstants;
import com.pdd.context.BaseContext;
import com.pdd.dto.CartBatchDeleteDTO;
import com.pdd.dto.CartCheckDTO;
import com.pdd.dto.CartDTO;
import com.pdd.entity.CartItem;
import com.pdd.entity.Product;
import com.pdd.mapper.ProductMapper;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.CartService;
import com.pdd.utils.CartJsonUtil;
import com.pdd.vo.CartVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class CartServiceImpl implements CartService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private ProductMapper productMapper;

    /**
     * 添加商品到购物车
     * @param cartDTO
     * @return
     */
    @Override
    public Result<Void> addCart(CartDTO cartDTO) {
        Long userId = BaseContext.getCurrentId();
        String cartKey = String.format(RedisConstants.CART_KEY, userId);
        String productIdStr = cartDTO.getProductId().toString();

        // 1. 查库校验商品是否存在
        Product product = productMapper.selectById(cartDTO.getProductId());
        if (product == null || Objects.equals(product.getDeleted(), 1) || !Objects.equals(product.getStatus(), 1)) {
            return Result.error(ResultCode.BAD_REQUEST, "商品不存在或已下架");
        }

        // 2. 购物车已有该商品 → 累加数量；没有 → 新增
        int newQuantity = cartDTO.getQuantity();
        String existingJson = (String) stringRedisTemplate.opsForHash().get(cartKey, productIdStr);
        if (existingJson != null) {
            CartItem existing = CartJsonUtil.parse(existingJson);
            if (existing != null) {
                newQuantity += existing.getQuantity();
            }
        }
        if (newQuantity > product.getStock()) {
            return Result.error(ResultCode.BAD_REQUEST, "超出库存上限（库存: " + product.getStock() + "）");
        }

        // 3. 构建 CartItem（商品快照 + 数量 + 总价），序列化写入 Redis Hash
        CartItem item = CartItem.builder()
                .productId(product.getId())
                .productName(product.getName())
                .mainImage(product.getMainImage())
                .price(product.getPrice())
                .stock(product.getStock())
                .quantity(newQuantity)
                .totalPrice(product.getPrice().multiply(BigDecimal.valueOf(newQuantity)))
                .addTime(System.currentTimeMillis())
                .build();
        stringRedisTemplate.opsForHash().put(cartKey, productIdStr, CartJsonUtil.toJson(item));//写入购物车
        stringRedisTemplate.expire(cartKey, RedisConstants.CART_TTL, TimeUnit.SECONDS);//设置购物车过期时间

        log.info("添加购物车成功，userId={}, productId={}, quantity={}", userId, cartDTO.getProductId(), newQuantity);
        return Result.okWithMessage("已添加到购物车");
    }
    /**
     * 获取购物车列表
     */
    @Override
    public Result<List<CartVO>> getCartList() {
        Long userId = BaseContext.getCurrentId();
        String cartKey = String.format(RedisConstants.CART_KEY, userId);
        String selectedKey = String.format(RedisConstants.CART_SELECTED_KEY, userId);

        // 1. Redis Hash 取出所有条目
        Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(cartKey);
        if (entries.isEmpty()) {
            return Result.ok(Collections.emptyList());//购物车为空
        }

        // 2. Redis Set 取出勾选集合
        Set<String> selectedSet = stringRedisTemplate.opsForSet().members(selectedKey);
        if (selectedSet == null) {
            selectedSet = Collections.emptySet();
        }

        // 3. 遍历 Hash 的 value（CartItem JSON），直接拼 CartVO，没有任何 DB 查询
        List<CartVO> cartList = new ArrayList<>();
        for (Object value : entries.values()) {
            CartItem item = CartJsonUtil.parse((String) value);
            if (item == null) {
                continue;
            }
            CartVO vo = CartVO.builder()
                    .productId(item.getProductId())
                    .productName(item.getProductName())   // ← 来自 Redis 快照
                    .mainImage(item.getMainImage())        // ← 来自 Redis 快照
                    .price(item.getPrice())                // ← 来自 Redis 快照
                    .stock(item.getStock())                // ← 来自 Redis 快照
                    .quantity(item.getQuantity())          // ← 来自 Redis 快照
                    .totalPrice(item.getTotalPrice())      // ← 总价 = 单价 × 数量
                    .selected(selectedSet.contains(item.getProductId().toString()))
                    .build();
            cartList.add(vo);
        }
        return Result.ok(cartList);
    }
    /**
     * 更新购物车商品数量（设置为指定值，非累加）
     */
    @Override
    public Result<Void> updateCartQuantity(CartDTO cartDTO) {
        // 1. 参数校验
        if (cartDTO.getQuantity() == null || cartDTO.getQuantity() <= 0) {
            return Result.error(ResultCode.BAD_REQUEST, "商品数量必须大于0");
        }

        Long userId = BaseContext.getCurrentId();
        String cartKey = String.format(RedisConstants.CART_KEY, userId);
        String productIdStr = cartDTO.getProductId().toString();

        // 2. 校验购物车中是否存在该商品
        String existingJson = (String) stringRedisTemplate.opsForHash().get(cartKey, productIdStr);
        if (existingJson == null) {
            return Result.error(ResultCode.BAD_REQUEST, "该商品不在购物车中");
        }
        CartItem existing = CartJsonUtil.parse(existingJson);
        if (existing == null) {
            return Result.error(ResultCode.INTERNAL_ERROR, "购物车数据异常");
        }

        // 3. 查库校验商品是否仍然上架，同时获取最新库存
        Product product = productMapper.selectById(cartDTO.getProductId());
        if (product == null || Objects.equals(product.getDeleted(), 1) || !Objects.equals(product.getStatus(), 1)) {
            // 商品已失效，从购物车移除
            stringRedisTemplate.opsForHash().delete(cartKey, productIdStr);
            return Result.error(ResultCode.BAD_REQUEST, "商品已下架，已从购物车移除");
        }

        // 4. 校验数量不超过库存
        int newQuantity = cartDTO.getQuantity();
        if (newQuantity > product.getStock()) {
            return Result.error(ResultCode.BAD_REQUEST, "超出库存上限（库存: " + product.getStock() + "）");
        }

        // 5. 更新数量 + 刷新商品快照 + 重算总价
        existing.setQuantity(newQuantity);
        existing.setProductName(product.getName());
        existing.setMainImage(product.getMainImage());
        existing.setPrice(product.getPrice());
        existing.setStock(product.getStock());
        existing.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(newQuantity)));

        // 6. 写回 Redis
        stringRedisTemplate.opsForHash().put(cartKey, productIdStr, CartJsonUtil.toJson(existing));
        stringRedisTemplate.expire(cartKey, RedisConstants.CART_TTL, TimeUnit.SECONDS);

        log.info("更新购物车成功，userId={}, productId={}, quantity={}", userId, cartDTO.getProductId(), newQuantity);
        return Result.okWithMessage("已更新购物车");
    }
    /**
     * 删除购物车单品
     */
    @Override
    public Result<Void> deleteCart(Long id) {
        Long userId = BaseContext.getCurrentId();
        String cartKey = String.format(RedisConstants.CART_KEY, userId);
        String selectedKey = String.format(RedisConstants.CART_SELECTED_KEY, userId);
        String productIdStr = id.toString();

        // 1. 校验购物车中是否存在该商品
        if (!stringRedisTemplate.opsForHash().hasKey(cartKey, productIdStr)) {
            return Result.error(ResultCode.BAD_REQUEST, "该商品不在购物车中");
        }

        // 2. 删除 Hash 中的商品 + 清理勾选状态
        stringRedisTemplate.opsForHash().delete(cartKey, productIdStr);
        stringRedisTemplate.opsForSet().remove(selectedKey, productIdStr);

        log.info("删除购物车成功，userId={}, productId={}", userId, id);
        return Result.okWithMessage("删除成功");
    }

    /**
     * 全选 / 取消全选
     */
    @Override
    public Result<Void> checkAll(CartCheckDTO cartCheckDTO) {
        if (cartCheckDTO.getChecked() == null) {
            return Result.error(ResultCode.BAD_REQUEST, "checked参数不能为空");
        }

        Long userId = BaseContext.getCurrentId();
        String cartKey = String.format(RedisConstants.CART_KEY, userId);
        String selectedKey = String.format(RedisConstants.CART_SELECTED_KEY, userId);

        if (cartCheckDTO.getChecked()) {
            // 全选：将购物车中所有商品ID写入勾选Set
            Set<Object> productIds = stringRedisTemplate.opsForHash().keys(cartKey);
            if (productIds != null && !productIds.isEmpty()) {
                stringRedisTemplate.opsForSet().add(selectedKey,
                        productIds.toArray(new String[0]));
            }
        } else {
            // 取消全选：清空勾选Set
            stringRedisTemplate.delete(selectedKey);
        }

        log.info("购物车{}，userId={}", cartCheckDTO.getChecked() ? "全选" : "取消全选", userId);
        return Result.okWithMessage("操作成功");
    }

    /**
     * 批量删除购物车商品
     */
    @Override
    public Result<Map<String, Integer>> batchDelete(CartBatchDeleteDTO dto) {
        List<Long> productIds = dto.getProductIds();
        if (productIds == null || productIds.isEmpty()) {
            return Result.error(ResultCode.BAD_REQUEST, "商品ID列表不能为空");
        }

        Long userId = BaseContext.getCurrentId();
        String cartKey = String.format(RedisConstants.CART_KEY, userId);
        String selectedKey = String.format(RedisConstants.CART_SELECTED_KEY, userId);

        // 转换 ID 列表为 String[]
        String[] hashKeys = productIds.stream().map(Object::toString).toArray(String[]::new);

        // 批量删除 Hash 中的商品
        Long deletedCount = stringRedisTemplate.opsForHash().delete(cartKey, (Object[]) hashKeys);

        // 批量清理勾选状态
        stringRedisTemplate.opsForSet().remove(selectedKey, (Object[]) hashKeys);

        log.info("批量删除购物车成功，userId={}, productIds={}, deletedCount={}",
                userId, productIds, deletedCount);

        Map<String, Integer> result = new HashMap<>();
        result.put("deletedCount", deletedCount != null ? deletedCount.intValue() : 0);
        return Result.ok(result);
    }
}