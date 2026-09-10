package com.pdd.service;

import com.pdd.dto.OrderDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.vo.OrderCreateVO;
import com.pdd.vo.OrderDetailVO;
import com.pdd.vo.OrderVO;

public interface OrderUserService {
    /**
     * 创建订单
     */
    Result<OrderCreateVO> createOrder(OrderDTO orderDTO);
    /**
     * 分页查询我的订单（按状态筛选）
     */
    Result<PageResult<OrderVO>> listOrders(Integer status, Integer page, Integer size);
    /**
     * 模拟订单支付
     */
    Result<Void> payOrder(Long orderId);
    /**
     * 手动取消未付款订单
     * @param orderId 订单ID
     */
    Result<Void> cancelOrder(Long orderId);
    /**
     * 查询订单详情
     */
    Result<OrderDetailVO> getOrderDetail(Long orderId);
    /**
     * 确认收货
     */
    Result<Void> confirmOrder(Long orderId);
}
