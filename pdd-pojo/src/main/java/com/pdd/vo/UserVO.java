package com.pdd.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserVO {
    private Long id;// 主键

    private String phone;// 手机号

    private String username;// 用户名

    private String avatar;// 头像

    private Integer gender;// 性别

    private Integer role;// 角色

    private Integer status;// 状态

    private String lastLoginAt;// 最后登录时间

    private String createTime;// 创建时间
}
