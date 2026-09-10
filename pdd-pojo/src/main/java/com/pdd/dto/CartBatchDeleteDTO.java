package com.pdd.dto;

import lombok.Data;

import java.util.List;

@Data
public class CartBatchDeleteDTO {
    private List<Long> productIds; // 商品ID数组
}
