package com.pdd.vo;

import lombok.Data;

@Data
public class UserAddressVO {
    private Long id;//地址ID

    private String receiverName;//收货人

    private String receiverPhone;//手机号

    private String province;//省份

    private String city;//城市

    private String district;//区域

    private String detailAddress;//详细地址

    private String isDefault;//是否默认地址
}
