package com.pdd.dto;

import lombok.Data;

@Data
public class CommentDTO {

    private Long orderId;// 订单ID

    private Long productId;// 商品ID

    private Integer star;// 评分星级：1~5

    private String content;// 评价文字内容（≤500字）

    private String[] images;// 评价图片URL数组
}
