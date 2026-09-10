package com.pdd.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartVO implements Serializable {

    private Long productId;       // 商品ID
    private String productName;   // 商品名称
    private String mainImage;     // 商品主图
    private BigDecimal price;     // 商品单价
    private Integer stock;        // 库存
    private Integer quantity;     // 数量
    private Boolean selected;     // 是否勾选
    private BigDecimal totalPrice; // 总价
   }
