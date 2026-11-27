package com.pdd.mq;

import cn.hutool.core.lang.UUID;
import com.pdd.entity.ChatMessage;
import com.pdd.exception.BizException;
import com.pdd.config.ChatMqConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 聊天消息生产者：只做轻量参数校验 + 投递，不碰数据库。
 * WS 线程和 HTTP 线程都走这里，避免两条链路逻辑分叉。
 */
@Slf4j
@Component
public class ChatMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    public ChatMessageProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * 投递一条聊天消息
     * @return 客户端消息id（用于幂等和前端对账）
     */
    public String send(Long senderId, Long receiverId, String content, Integer type) {
        if (receiverId == null) {
            throw new BizException("接收方不能为空");
        }
        if (receiverId.equals(senderId)) {
            throw new BizException("不能给自己发消息");
        }
        if (content == null || content.isBlank()) {
            throw new BizException("消息内容不能为空");
        }

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setSenderId(senderId);
        chatMessage.setReceiverId(receiverId);
        chatMessage.setType(type == null ? 0 : type);
        chatMessage.setContent(content);
        chatMessage.setClientMsgId(UUID.randomUUID().toString(true));// 客户端消息id，用于幂等和对账

        // fanout 交换机会忽略 routing key，直接广播给所有绑定队列
        rabbitTemplate.convertAndSend(ChatMqConfig.MESSAGE_EXCHANGE, "", chatMessage);

        log.info("消息已投递 MQ：sender={}, receiver={}, clientMsgId={}",
                senderId, receiverId, chatMessage.getClientMsgId());
        return chatMessage.getClientMsgId();
    }
}
