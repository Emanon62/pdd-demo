package com.pdd.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ChatMessage {
    private Long id;

    private Long senderId;//发送者id

    private Long receiverId;//接收者id

    private Integer type;//消息类型 0:文本 1:图片 2:文件

    private String content;//消息内容

    private Integer status;//消息状态 0:未读 1:已读

    private Integer senderDeleted;//发送者是否删除 0:否 1:是

    private Integer receiverDeleted;//接收者是否删除 0:否 1:是

    private String clientMsgId;//客户端消息id，用于消费端幂等

    private LocalDateTime createTime;//发送时间

}
