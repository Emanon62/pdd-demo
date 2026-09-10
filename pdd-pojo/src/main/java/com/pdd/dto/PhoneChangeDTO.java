package com.pdd.dto;

import lombok.Data;

@Data
public class PhoneChangeDTO {
    private String newPhone;//新手机号

    private String code;//验证码
}
