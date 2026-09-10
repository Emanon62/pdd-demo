package com.pdd.controller.user;

import com.pdd.dto.CartBatchDeleteDTO;
import com.pdd.dto.CartCheckDTO;
import com.pdd.dto.CartDTO;
import com.pdd.result.Result;
import com.pdd.service.CartService;
import com.pdd.vo.CartVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/user/cart")
public class CartController {

    @Autowired
    private CartService cartService;
    /*
     * 添加商品到购物车
     */
    @PostMapping
    public Result<Void> addCart(@RequestBody CartDTO cartDTO) {
        log.info("添加购物车，productId={}, quantity={}", cartDTO.getProductId(), cartDTO.getQuantity());
        return cartService.addCart(cartDTO);
    }
    /**
     * 获取购物车列表
     */
    @GetMapping("/list")
    public Result<List<CartVO>> getCartList() {
        log.info("获取购物车列表");
        return cartService.getCartList();
    }
    /**
     * 更新购物车商品数量
     */
    @PutMapping
    public Result<Void> updateCartQuantity(@RequestBody CartDTO cartDTO) {
        log.info("更新购物车商品数量，productId={}, quantity={}", cartDTO.getProductId(), cartDTO.getQuantity());
        return cartService.updateCartQuantity(cartDTO);
    }
    /**
     * 删除购物车单品
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteCart(@PathVariable Long id) {
       log.info("删除购物车商品，productId={}", id);
       return cartService.deleteCart(id);
    }

    /**
     * 全选 / 取消全选
     */
    @PutMapping("/check")
    public Result<Void> checkAll(@RequestBody CartCheckDTO cartCheckDTO) {
        log.info("购物车全选/取消全选，checked={}", cartCheckDTO.getChecked());
        return cartService.checkAll(cartCheckDTO);
    }

    /**
     * 批量删除购物车商品
     */
    @DeleteMapping("/batch")
    public Result<Map<String, Integer>> batchDelete(@RequestBody CartBatchDeleteDTO dto) {
        log.info("批量删除购物车商品，productIds={}", dto.getProductIds());
        return cartService.batchDelete(dto);
    }
}
