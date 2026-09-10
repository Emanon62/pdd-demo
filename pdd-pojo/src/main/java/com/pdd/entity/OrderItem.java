package com.pdd.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderItem implements Serializable {

    private Long id;// 明细ID（主键）

    private Long orderId;// 订单ID

    private String orderNo;// 订单编号（冗余字段，方便查询）

    private Long productId;// 商品ID

    private String productName;// 商品名称（快照）

    private String productImage;// 商品图片（快照）

    private BigDecimal price;// 商品单价（下单时价格）

    private Integer quantity;// 购买数量

    private BigDecimal totalAmount;// 小计金额（price × quantity）

    private Integer isFlashSale;// 是否秒杀商品：0-否, 1-是

    private LocalDateTime createTime;// 创建时间
}
