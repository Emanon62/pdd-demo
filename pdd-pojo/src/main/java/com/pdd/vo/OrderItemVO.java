package com.pdd.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemVO {

    private Long id;// 明细ID

    private Long productId;// 商品ID

    private String productName;// 商品名称（快照）

    private String productImage;// 商品图片（快照）

    private BigDecimal price;// 商品单价

    private Integer quantity;// 购买数量

    private BigDecimal totalAmount;// 小计金额

    private Integer isFlashSale;// 是否秒杀商品：0-否, 1-是
}
