package com.pdd.mapper;

import com.pdd.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderUserMapper {

    /**
     * 插入订单
     */
    int insert(Order order);

    /**
     * 分页查询我的订单（按状态筛选）
     */
    List<Order> selectPage(@Param("userId") Long userId,
                           @Param("status") Integer status,
                           @Param("offset") int offset,
                           @Param("limit") int limit);

    /**
     * 统计我的订单数量（按状态筛选）
     */
    long countPage(@Param("userId") Long userId, @Param("status") Integer status);

    /**
     * 根据订单ID查询订单
     */
    Order selectById(Long orderId);

    /**
     * 原子支付：仅当订单状态为待付款(0)时更新为已付款(1)
     */
    int pay(@Param("orderId") Long orderId,
            @Param("paymentTime") LocalDateTime paymentTime,
            @Param("updateTime") LocalDateTime updateTime);

    /**
     * 原子取消：仅待付款(0)订单可更新为已取消(3)
     */
    int cancel(@Param("orderId") Long orderId,
               @Param("cancelTime") LocalDateTime cancelTime,
               @Param("updateTime") LocalDateTime updateTime);

    /**
     * 原子确认收货：仅已付款(1)订单可更新为已完成(2)
     */
    int confirm(@Param("orderId") Long orderId,
                @Param("completeTime") LocalDateTime completeTime,
                @Param("updateTime") LocalDateTime updateTime);

    /**
     * 查询用户在指定秒杀活动是否已有订单（防重复下单）
     */
    Order selectSeckillById(@Param("seckillId") Long seckillId, @Param("userId") Long userId);
}