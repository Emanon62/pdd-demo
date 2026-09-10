package com.pdd.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteVO {

    private Long id;              // 等同于 productId（纯 Redis 无独立记录ID）
    private Long productId;       // 商品ID
    private String productName;   // 商品名称
    private String productImage;  // 商品主图
    private BigDecimal price;     // 商品价格
    private Integer stock;        // 库存
    private Integer status;       // 状态
    private LocalDateTime createTime; // 收藏时间
}
