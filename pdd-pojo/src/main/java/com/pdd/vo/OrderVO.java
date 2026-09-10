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
public class OrderVO {

    private Long id;// 订单ID

    private String orderNo;// 订单编号

    private BigDecimal totalAmount;// 商品总金额

    private BigDecimal payAmount;// 实付金额

    private Long seckillId;// 秒杀活动ID

    private Integer status;// 订单状态：0-待付款, 1-已付款, 2-已完成, 3-已取消

    private String remark;// 用户备注

    private List<OrderItemVO> items;// 订单明细列表

    private LocalDateTime createTime;// 创建时间
}
