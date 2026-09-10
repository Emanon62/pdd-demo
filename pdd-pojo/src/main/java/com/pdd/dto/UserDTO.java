package com.pdd.dto;

import lombok.Data;

@Data
public class UserDTO {
    private Long id;// 用户ID

    private String phone;// 手机号

    private String username;// 用户名

    private String password;// 密码

    private String avatar;// 头像

    private Integer gender;// 性别

    private String code;// 验证码
}
