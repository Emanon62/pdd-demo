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
public class ReplyVO {

    private Long id;// 回复ID

    private Long userId;// 回复用户ID

    private String username;// 回复用户昵称

    private String avatar;// 回复用户头像

    private String content;// 回复文字内容

    private List<String> images;// 回复图片URL列表

    private Long replyToId;// 被回复的评价/回复ID

    private Long replyToUserId;// 被回复的用户ID

    private String replyToUsername;// 被回复的用户昵称（@某人）

    private LocalDateTime createTime;// 回复时间
}
