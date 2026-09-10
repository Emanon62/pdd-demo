package com.pdd.entity;

import lombok.Data;

import java.io.Serializable;

@Data
public class SeckillMessage implements Serializable {
    private String messageId;// 消息唯一ID（雪花算法生成，消费者做幂等去重）
    private Long seckillId;
    private Long userId;
    private Long addressId;
    private Integer quantity;
}
