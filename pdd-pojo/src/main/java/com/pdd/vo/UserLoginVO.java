package com.pdd.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 登录响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserLoginVO implements Serializable {

    /** JWT 访问令牌 */
    private String token;

    /** 用户ID */
    private Long userId;

    /** 脱敏手机号 */
    private String phone;

    /** 用户名 */
    private String username;

    /** 头像URL */
    private String avatar;

    /** 性别：0-未知, 1-男, 2-女 */
    private Integer gender;

    /** 角色：0-普通用户, 1-管理员 */
    private Integer role;
}
