package com.pdd.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductDTO {
    // 商品ID（更新时必填，新增时不传）
    private Long id;

    // 商品名称
    private String name;

    // 所属分类ID
    private Long categoryId;

    // 商品原价（元）
    private BigDecimal price;

    // 商品库存
    private Integer stock;

    // 商品简介/副标题
    private String description;

    // 商品详情（富文本HTML）
    private String detail;

    // 商品主图URL
    private String mainImage;

    // 商品轮播图URL数组
    private String[] images;
}