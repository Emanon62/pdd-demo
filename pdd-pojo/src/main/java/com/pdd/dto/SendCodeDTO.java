package com.pdd.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class SendCodeDTO implements Serializable {

    /**
     * 手机号（11位）
     */
    private String phone;

    /**
     * 验证码类型：1-注册, 2-找回密码, 3-修改绑定手机号
     */
    private Integer type;
}
