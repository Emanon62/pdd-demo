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
public class OrderCreateVO {

    private Long orderId;// 订单ID

    private String orderNo;// 订单编号

    private BigDecimal payAmount;// 实付金额

    private Integer status;// 订单状态
}
