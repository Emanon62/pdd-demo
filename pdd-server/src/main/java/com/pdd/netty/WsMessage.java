package com.pdd.netty;

import lombok.Data;

@Data
public class WsMessage {
    private String type;    // 消息类型：chat(聊天) / read(已读回执) / system(系统提示) / echo(调试回显)
    private Long from;      // 发送者用户id（服务端转发时填充）
    private Long to;        // 接收者用户id
    private Long messageId; // 消息id（落库后填充）
    private String content; // 消息内容
}