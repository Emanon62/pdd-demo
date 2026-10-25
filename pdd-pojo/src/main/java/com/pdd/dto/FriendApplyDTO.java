package com.pdd.dto;

import lombok.Data;

@Data
public class FriendApplyDTO {
    private Integer status;//状态 0:未处理 1:同意 2:拒绝

    private String phone;//好友手机号
}