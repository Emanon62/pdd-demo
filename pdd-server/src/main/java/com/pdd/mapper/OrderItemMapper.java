package com.pdd.mapper;

import com.pdd.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderItemMapper {

    /**
     * 插入订单明细
     */
    int insert(OrderItem orderItem);

    /**
     * 根据订单ID列表批量查询明细
     */
    List<OrderItem> selectByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 根据订单ID和商品ID查询明细（校验商品是否属于该订单）
     */
    OrderItem selectByOrderIdAndProductId(@Param("orderId") Long orderId, @Param("productId") Long productId);
}
