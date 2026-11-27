package com.pdd.dto;

import lombok.Data;

@Data
public class ChatMessageDTO {
    private Long receiverId;//接收者id

    private Integer type;//消息类型 0:文本 1:图片 2:文件

    private String content;//消息内容
}
