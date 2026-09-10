package com.pdd.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class Comment implements Serializable {

    private Long id;// 评价ID（主键）

    private Long productId;// 商品ID

    private Long userId;// 发表用户ID

    private Long parentId;// 父级ID：0-顶级评价, >0-回复所属的顶级评价ID

    private Long replyToId;// 直接回复的目标ID（顶级评价或某条回复），用于@某人

    private Long replyToUserId;// 被回复的用户ID

    private Long orderId;// 订单ID（仅顶级评价，回复为NULL）

    private String orderNo;// 订单编号（仅顶级评价，回复为NULL）

    private Integer star;// 评分星级：1~5（仅顶级评价，回复为NULL）

    private String content;// 评价/回复文字内容

    private String images;// 图片URL列表（JSON数组字符串）

    private LocalDateTime createTime;// 发表时间

    private Integer deleted;// 逻辑删除：0-正常, 1-已删除
}
