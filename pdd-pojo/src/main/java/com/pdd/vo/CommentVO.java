package com.pdd.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentVO {

    private Long id;// 评价ID

    private Long userId;// 用户ID

    private String username;// 用户名

    private String avatar;// 用户头像

    private Integer star;// 评分星级：1~5

    private String content;// 评价文字内容

    private List<String> images;// 评价图片URL列表

    private LocalDateTime createTime;// 评价时间

    private Integer replyCount;// 回复总数

    private List<ReplyVO> replies;// 回复列表（前N条）
}
