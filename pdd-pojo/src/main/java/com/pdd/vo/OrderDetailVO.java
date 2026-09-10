package com.pdd.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderDetailVO {

    private Long id;// 订单ID

    private String orderNo;// 订单编号

    private Long userId;// 用户ID

    private UserAddressVO addressSnapshot;// 收货地址快照（下单时的完整地址）

    private BigDecimal totalAmount;// 商品总金额

    private BigDecimal payAmount;// 实付金额

    private Integer status;// 订单状态：0-待付款, 1-已付款, 2-已完成, 3-已取消

    private LocalDateTime paymentTime;// 支付时间

    private LocalDateTime completeTime;// 完成时间

    private LocalDateTime cancelTime;// 取消时间

    private String cancelReason;// 取消原因

    private Long seckillId;// 秒杀活动ID

    private String remark;// 用户备注

    private List<OrderItemVO> items;// 订单明细列表

    private LocalDateTime createTime;// 创建时间

    private LocalDateTime updateTime;// 更新时间

}
