package com.pdd.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserAddress {
    private Long id;//地址ID

    private Long userId;//用户ID

    private String receiverName;//收货人

    private String receiverPhone;//手机号

    private String province;//省份

    private String city;//城市

    private String district;//区域

    private String detailAddress;//详细地址

    private String isDefault;//默认地址 0-否 1-是

    private LocalDateTime createTime;// 创建时间

    private LocalDateTime updateTime;// 更新时间
}
