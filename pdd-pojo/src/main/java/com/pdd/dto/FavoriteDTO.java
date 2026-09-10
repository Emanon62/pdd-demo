package com.pdd.dto;

import lombok.Data;

@Data
public class FavoriteDTO {
    //页码
    private int page;

    //每页显示记录数
    private int size;

    //商品id
    private Long productId;
}
