package com.pdd.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pdd.entity.CartItem;
import lombok.extern.slf4j.Slf4j;

/**
 * 购物车条目 JSON 序列化 / 反序列化工具
 */
@Slf4j
public class CartJsonUtil {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 序列化 CartItem → JSON
     *
     * @param item 购物车条目
     * @return JSON 字符串
     */
    public static String toJson(CartItem item) {
        try {
            return MAPPER.writeValueAsString(item);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("序列化CartItem失败", e);
        }
    }

    /**
     * 反序列化 JSON → CartItem，失败返回 null
     *
     * @param json JSON 字符串
     * @return CartItem，解析失败返回 null
     */
    public static CartItem parse(String json) {
        try {
            return MAPPER.readValue(json, CartItem.class);// 反序列化JSON为CartItem对象
        } catch (JsonProcessingException e) {
            log.error("解析购物车JSON失败，json={}", json, e);
            return null;
        }
    }
}
