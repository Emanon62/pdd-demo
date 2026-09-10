package com.pdd.service;

import com.pdd.dto.CartBatchDeleteDTO;
import com.pdd.dto.CartCheckDTO;
import com.pdd.dto.CartDTO;
import com.pdd.result.Result;
import com.pdd.vo.CartVO;

import java.util.List;
import java.util.Map;

public interface CartService {

    /**
     * 添加商品到购物车
     */
    Result<Void> addCart(CartDTO cartDTO);
    /**
     * 获取购物车列表
     */
    Result<List<CartVO>> getCartList();
    /**
     * 更新购物车商品数量
     */
    Result<Void> updateCartQuantity(CartDTO cartDTO);
    /**
     * 删除购物车单品
     */
    Result<Void> deleteCart(Long id);
    /**
     * 全选 / 取消全选
     */
    Result<Void> checkAll(CartCheckDTO cartCheckDTO);
    /**
     * 批量删除购物车商品
     */
    Result<Map<String, Integer>> batchDelete(CartBatchDeleteDTO dto);
}
