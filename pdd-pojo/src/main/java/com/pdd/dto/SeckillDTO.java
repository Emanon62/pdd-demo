package com.pdd.dto;

import lombok.Data;

@Data
public class SeckillDTO {
    private Long flashSaleId;//秒杀活动id

    private Long addressId;//收货地址

    private Integer quantity;//购买数量
}
