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
public class SeckillVO {

    private Long id;                 // 秒杀活动ID
    private Long productId;          // 商品ID
    private String productName;      // 商品名称
    private String productImage;     // 商品主图
    private BigDecimal originalPrice;// 商品原价
    private BigDecimal flashPrice;   // 秒杀价格
    private Integer flashStock;      // 秒杀库存
    private Integer limitPerUser;    // 单人限购数量
    private LocalDateTime startTime; // 活动开始时间
    private LocalDateTime endTime;   // 活动结束时间
    private Integer status;          // 状态：0-停用, 1-启用
    private Long remainingTime;      // 距离开始/结束的秒数（负数表示已结束）
    private Integer stockPercent;    // 库存剩余百分比（从 Redis 读取）
}
