package com.pdd.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailVO {

    private Long id;//商品id
    private String name;//商品名称
    private Long categoryId;//分类id
    private String categoryName;//分类名称
    private BigDecimal price;//商品价格
    private Integer stock;//库存
    private String description;//商品描述
    private String detail;//商品详情
    private String mainImage;//主图
    private List<String> images;//商品图片
    private Integer sales;//销售量
    private Integer status;//状态
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
}
