package com.pdd.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserFriendApply {
    private Long id;

    private Long applyUserId;//申请用户id

    private Long targetUserId;//被申请用户id

    private Integer status;//状态 0:未处理 1:同意 2:拒绝

    private Integer deleteStatus;//删除标志 0:未删除 1:已删除

    private LocalDateTime createTime;//申请时间

    private LocalDateTime updateTime;//更新时间
}
