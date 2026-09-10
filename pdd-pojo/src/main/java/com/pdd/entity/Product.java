package com.pdd.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Product implements Serializable {

    private Long id;//商品id
    private String name;//商品名称
    private Long categoryId;//分类id
    private String categoryName;//分类名称（关联查询字段，非表字段）
    private BigDecimal price;//商品价格
    private Integer stock;//库存
    private String description;//商品描述
    private String detail;//商品详情
    private String mainImage;//主图
    private String images;       // JSON string, 业务层自行解析
    private Integer sales;//销售量
    private Integer status;//状态
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
    private Integer deleted;//是否删除
}
