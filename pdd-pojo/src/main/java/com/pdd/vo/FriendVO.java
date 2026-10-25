package com.pdd.vo;

import lombok.Data;

@Data
public class FriendVO {
    private Long id;// 好友用户id

    private String phone;// 手机号

    private String username;// 用户名

    private String avatar;// 头像

    private Integer gender;// 性别
}
