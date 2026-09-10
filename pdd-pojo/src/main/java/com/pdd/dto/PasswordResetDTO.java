package com.pdd.dto;

import lombok.Data;

@Data
public class PasswordResetDTO {
    private String phone;//手机号

    private String code;//验证码

    private String newPassword;//新密码
}
