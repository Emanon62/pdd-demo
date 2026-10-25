package com.pdd.entity;

import lombok.Data;

import java.time.LocalDateTime;
@Data
public class UserFriend {
    private Long id;

    private Long userId;//申请用户id

    private Long friendId;//好友用户id

    private Integer status;//状态 0:正常 1:拉黑

    private LocalDateTime createTime;//申请时间

    private LocalDateTime updateTime;//更新时间
}
