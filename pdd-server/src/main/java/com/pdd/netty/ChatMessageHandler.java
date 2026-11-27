package com.pdd.netty;

import com.pdd.mq.ChatMessageProducer;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.PingWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 聊天消息处理器（业务入口）
 * 职责只做「传输」：解析帧 → 投递 MQ。落库和推送都交给消费者异步完成，
 * Netty 的 IO 线程不再阻塞在数据库写入上。
 */
@Slf4j
public class ChatMessageHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private final WebSocketSessionManager sessionManager;// 在线用户管理
    private final ChatMessageProducer chatMessageProducer;// 消息生产者
    private final ObjectMapper objectMapper = new ObjectMapper();// JSON 处理器

    public ChatMessageHandler(WebSocketSessionManager sessionManager, ChatMessageProducer chatMessageProducer) {
        this.sessionManager = sessionManager;
        this.chatMessageProducer = chatMessageProducer;
    }
    /**
     * 收到客户端发来的消息
     * ChannelHandlerContext ctx: 当前请求的 channel
     * TextWebSocketFrame frame: 客户端发来的数据帧
     */
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) throws Exception {
        String text = frame.text();
        // 发送者就是握手时绑定的 userId
        Long senderId = ctx.channel().attr(AuthHandler.USER_ID).get();

        WsMessage msg;
        try {
            msg = objectMapper.readValue(text, WsMessage.class);
        } catch (Exception e) {
            sendTo(ctx.channel(), "system", "消息格式错误：" + e.getMessage());
            return;
        }

        log.info("收到消息，sender={}, msg={}", senderId, text);

        if ("chat".equals(msg.getType()) && msg.getTo() != null) {
            // 只做轻量参数校验并投递 MQ；落库、好友校验、推送都在消费端完成
            try {
                chatMessageProducer.send(senderId, msg.getTo(), msg.getContent(), 0);
            } catch (RuntimeException e) {
                sendTo(ctx.channel(), "system", e.getMessage());
            }
        } else {
            // 没有目标用户，原样回显，方便调试握手是否通了
            sendTo(ctx.channel(), "echo", "收到：" + msg.getContent());
        }
    }

    /**
     * 给指定 channel 发一条系统消息
     */
    private void sendTo(Channel channel, String type, String content) {
        WsMessage msg = new WsMessage();
        msg.setType(type);
        msg.setContent(content);
        try {
            channel.writeAndFlush(new TextWebSocketFrame(objectMapper.writeValueAsString(msg)));
        } catch (Exception e) {
            log.error("发送消息失败", e);
        }
    }

    /**
     * 心跳：60 秒无读写，发一个 Ping 保活。
     * 浏览器收到 Ping 会自动回 Pong（协议层，JS 无感知）；对方真死的话 write 会失败，
     * 进而触发 exceptionCaught / channelInactive 完成清理。
     */
    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent && ((IdleStateEvent) evt).state() == IdleState.ALL_IDLE) {
            ctx.writeAndFlush(new PingWebSocketFrame());
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    /**
     * 连接断开时，从在线表移除
     */
    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        sessionManager.remove(ctx.channel());
        log.info("连接断开：{}，当前在线：{}", ctx.channel().remoteAddress(), sessionManager.onlineCount());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("ChatMessageHandler 异常", cause);
        ctx.close();
    }
}
