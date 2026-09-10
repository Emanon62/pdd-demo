package com.pdd.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class User implements Serializable {

    private Long id;// 主键
    private String phone;// 手机号
    private String username;// 用户名
    private String password;// 密码
    private String avatar;// 头像
    private Integer gender;// 性别
    private Integer role;// 角色
    private Integer status;// 状态
    private LocalDateTime lastLoginAt;// 最后登录时间
    private LocalDateTime createTime;// 创建时间
    private LocalDateTime updateTime;// 更新时间
    private Integer deleted;// 是否删除
}
