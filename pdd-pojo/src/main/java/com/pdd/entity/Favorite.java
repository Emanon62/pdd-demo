package com.pdd.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Favorite {
    private Long id;//收藏商品id

    private Long userId;//用户id

    private Long productId;//收藏商品id

    private LocalDateTime createTime;//收藏时间

}
