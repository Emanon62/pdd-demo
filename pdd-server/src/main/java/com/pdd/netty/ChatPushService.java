package com.pdd.netty;

import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * WebSocket 推送：MQ 消费者和 Netty 处理器共用。
 * 只负责「找到本地在线的 channel 并写帧」，找不到就放弃（离线消息靠拉历史）。
 */
@Slf4j
@Component
public class ChatPushService {

    private final WebSocketSessionManager sessionManager;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatPushService(WebSocketSessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    /**
     * 推送一条聊天消息给接收方（不在线则跳过）
     */
    public void pushChat(Long from, Long to, Long messageId, String content) {
        Channel channel = sessionManager.getChannel(to);
        if (channel == null || !channel.isActive()) {
            log.info("接收方 {} 不在线，消息已落库，等待其拉取历史", to);
            return;
        }
        WsMessage ws = new WsMessage();
        ws.setType("chat");
        ws.setFrom(from);
        ws.setTo(to);
        ws.setMessageId(messageId);
        ws.setContent(content);
        write(channel, ws);
    }

    /**
     * 推送一条系统提示（如业务校验失败）
     */
    public void pushSystem(Long userId, String content) {
        Channel channel = sessionManager.getChannel(userId);
        if (channel == null || !channel.isActive()) {
            log.info("用户 {} 不在线，系统提示未推送：{}", userId, content);
            return;
        }
        WsMessage ws = new WsMessage();
        ws.setType("system");
        ws.setContent(content);
        write(channel, ws);
    }
    /**
     * 写帧
     */
    private void write(Channel channel, WsMessage msg) {
        try {
            channel.writeAndFlush(new TextWebSocketFrame(objectMapper.writeValueAsString(msg)));
        } catch (Exception e) {
            log.error("推送 WebSocket 消息失败", e);
        }
    }
}
