package com.pdd.vo;

import lombok.Data;

@Data
public class ViewFriendApplyVO {
    private String phone;//手机号

    private String friendName;//好友名称

    private String friendAvatar;//好友头像

    private Integer status;//好友状态 0:未处理 1:已同意 2:已拒绝
}
