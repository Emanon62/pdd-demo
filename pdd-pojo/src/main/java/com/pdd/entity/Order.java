package com.pdd.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Order implements Serializable {

    private Long id;// 订单ID（主键）

    private String orderNo;// 订单编号（雪花算法生成，唯一）

    private Long userId;// 用户ID

    private Long addressId;// 收货地址ID

    private String addressSnapshot;// 收货地址快照（下单时的完整地址JSON）

    private BigDecimal totalAmount;// 商品总金额（元）

    private BigDecimal payAmount;// 实付金额（元）

    private Long seckillId;// 秒杀活动ID

    private Integer status;// 订单状态：0-待付款, 1-已付款, 2-已完成, 3-已取消

    private LocalDateTime paymentTime;// 支付时间

    private LocalDateTime completeTime;// 完成时间（确认收货）

    private LocalDateTime cancelTime;// 取消时间

    private String cancelReason;// 取消原因

    private String remark;// 用户备注

    private LocalDateTime createTime;// 创建时间

    private LocalDateTime updateTime;// 更新时间
}
