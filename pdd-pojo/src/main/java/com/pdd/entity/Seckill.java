package com.pdd.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Seckill implements Serializable {

    private Long id;//秒杀活动id
    private Long productId;//关联商品id
    private BigDecimal flashPrice;//秒杀价格（元）
    private Integer flashStock;//秒杀库存（独立于商品库存）
    private Integer limitPerUser;//单人限购数量
    private LocalDateTime startTime;//活动开始时间
    private LocalDateTime endTime;//活动结束时间
    private Integer status;//状态：0-停用, 1-启用
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
    private Integer deleted;//逻辑删除：0-未删除, 1-已删除
}
