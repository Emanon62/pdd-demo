package com.pdd.controller.user;

import com.pdd.dto.OrderDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.service.OrderUserService;
import com.pdd.vo.OrderCreateVO;
import com.pdd.vo.OrderDetailVO;
import com.pdd.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/user/order")
@Tag(name = "用户订单管理", description = "用户订单管理相关接口")
public class OrderUserController {
    @Autowired
    private OrderUserService orderUserService;
    /**
     * 购物车结算创建订单
     */
    @PostMapping
    @Operation(summary = "创建订单", description = "创建订单")
    public Result<OrderCreateVO> createOrder(@RequestBody OrderDTO orderDTO) {
        log.info("创建订单，orderDTO={}", orderDTO);
        return orderUserService.createOrder(orderDTO);
    }
    /**
     * 分页查询我的订单（按状态筛选）
     */
    @GetMapping("/list")
    @Operation(summary = "分页查询我的订单", description = "分页查询我的订单")
    public Result<PageResult<OrderVO>> listOrders(@RequestParam(required = false) Integer status,
                                                  @RequestParam(required = false, defaultValue = "1") Integer page,
                                                  @RequestParam(required = false, defaultValue = "10") Integer size) {
        log.info("分页查询我的订单，status={}, page={}, size={}", status, page, size);
        return orderUserService.
                listOrders(status, page, size);
    }
    /**
     * 查询订单详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "查询订单详情", description = "查询订单详情")
    public Result<OrderDetailVO> getOrderDetail(@PathVariable Long id) {
        log.info("查询订单详情，orderId={}", id);
        return orderUserService.getOrderDetail(id);
    }
    /**
     * 模拟订单支付
     */
    @PostMapping("/pay/{orderId}")
    @Operation(summary = "模拟订单支付", description = "模拟订单支付")
    public Result<Void> payOrder(@PathVariable Long orderId) {
        log.info("模拟订单支付，orderId={}", orderId);
        return orderUserService.payOrder(orderId);
    }
    /**
     * 手动取消未付款订单
     */
    @PutMapping("/cancel/{orderId}")
    @Operation(summary = "手动取消未付款订单", description = "手动取消未付款订单")
    public Result<Void> cancelOrder(@PathVariable Long orderId) {
        log.info("手动取消未付款订单，orderId={}", orderId);
        return orderUserService.cancelOrder(orderId);
    }
    /**
     * 确认收货
     */
    @PutMapping("/confirm/{id}")
    @Operation(summary = "确认收货", description = "确认收货")
    public Result<Void> confirmOrder(@PathVariable Long id) {
        log.info("确认收货，orderId={}", id);
        return orderUserService.confirmOrder(id);
    }
}
