package com.pdd.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 购物车 Redis 存储结构
 * 存入 cart:{userId} Hash 的 value，包含数量 + 商品快照，避免每次查库
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItem implements Serializable {

    private Long productId;        // 商品ID
    private String productName;    // 商品名称（快照）
    private String mainImage;      // 主图（快照）
    private BigDecimal price;      // 单价（快照，下单时以此为准）
    private Integer stock;         // 库存（快照，前端展示用）
    private Integer quantity;      // 购买数量
    private BigDecimal totalPrice; // 总价（快照，下单时以此为准）
    private Long addTime;          // 加入时间戳（ms）
}
