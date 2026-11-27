package com.pdd.mq;

import com.pdd.dto.ChatMessageDTO;
import com.pdd.entity.ChatMessage;
import com.pdd.exception.BizException;
import com.pdd.netty.ChatPushService;
import com.pdd.service.ChatMessageService;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 聊天消息消费者（手动 ack）。
 *
 * 三种结局：
 *   1. 正常：校验 + 落库 + 推送给在线的接收方 → ack
 *   2. 重复投递 / 业务校验失败 → 不重试，ack（失败时回推 system 提示发送方）
 *   3. 系统异常（DB 挂了等）→ nack 且不重回队列 → 进死信队列，便于排查和补偿
 */
@Slf4j
@Component
public class ChatMessageConsumer {

    private final ChatMessageService chatMessageService;// 聊天消息服务
    private final ChatPushService chatPushService;// 聊天推送服务

    public ChatMessageConsumer(ChatMessageService chatMessageService, ChatPushService chatPushService) {
        this.chatMessageService = chatMessageService;
        this.chatPushService = chatPushService;
    }

    // 监听本实例专属队列（每台实例各一个，fanout 广播给它们各发一份）
    @RabbitListener(queues = "#{instanceQueue.name}")
    public void onMessage(ChatMessage chatMessage,
                          Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setReceiverId(chatMessage.getReceiverId());
        dto.setType(chatMessage.getType());
        dto.setContent(chatMessage.getContent());

        try {
            // 校验（好友、拉黑）+ 幂等落库
            Long messageId = chatMessageService.sendChatMessage(
                    chatMessage.getSenderId(), dto, chatMessage.getClientMsgId());

            // 落库成功后再推送给在线接收方
            chatPushService.pushChat(
                    chatMessage.getSenderId(), chatMessage.getReceiverId(), messageId, chatMessage.getContent());
            // 确认消息消费成功
            channel.basicAck(deliveryTag, false);
            log.info("消息消费成功：messageId={}, clientMsgId={}", messageId, chatMessage.getClientMsgId());
        } catch (DuplicateKeyException e) {
            // 同一条消息重复投递：已经落过库，直接确认
            log.warn("重复消息，已忽略：clientMsgId={}", chatMessage.getClientMsgId());
            channel.basicAck(deliveryTag, false);
        } catch (BizException e) {
            // 业务校验失败：重试也没用，提示发送方后确认
            log.warn("消息业务校验失败：{}", e.getMessage());
            chatPushService.pushSystem(chatMessage.getSenderId(), e.getMessage());
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            // 系统异常：交给死信队列
            log.error("消息消费失败，进入死信队列：clientMsgId={}", chatMessage.getClientMsgId(), e);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
