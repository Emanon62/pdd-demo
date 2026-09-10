package com.pdd.dto;

import lombok.Data;

@Data
public class ReplyDTO {

    private Long parentId;// 要回复的评价ID（顶级评价或某条回复）

    private String content;// 回复文字内容（≤500字）

    private String[] images;// 回复图片URL数组
}
