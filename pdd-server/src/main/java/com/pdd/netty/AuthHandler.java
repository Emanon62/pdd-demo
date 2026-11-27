package com.pdd.netty;

import com.pdd.constant.RedisConstants;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.*;
import io.netty.util.AttributeKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 握手鉴权处理器（放在 WebSocketServerProtocolHandler 之前）
 * 职责：拦截握手时的 HTTP 请求，从 URL 的 ?token=xxx 里取 token，
 *       查 Redis 拿到 userId，绑定到 channel 属性上，供后续业务使用。
 * 注意：这里用 ChannelInboundHandlerAdapter 而不是 SimpleChannelInboundHandler，
 *       因为不能把 FullHttpRequest 消费掉，必须 fireChannelRead 交给后面的握手处理器。
 */
@Slf4j
public class AuthHandler extends ChannelInboundHandlerAdapter {

    /** 绑在 channel 上的 userId 属性 key */
    public static final AttributeKey<Long> USER_ID = AttributeKey.valueOf("userId");

    private final StringRedisTemplate stringRedisTemplate;
    private final WebSocketSessionManager sessionManager;

    public AuthHandler(StringRedisTemplate stringRedisTemplate, WebSocketSessionManager sessionManager) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.sessionManager = sessionManager;
    }
    /**
     * 拦截握手时的 HTTP 请求，完成鉴权并绑定 userId 到 channel
     */
    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (msg instanceof FullHttpRequest request) {
            String token = extractToken(request.uri());// 从 uri 的 query 参数里取 token
            Long userId = resolveUserId(token);
            if (userId == null) {
                // 鉴权失败：回 401 并断开，不再触发握手
                log.warn("WebSocket 握手鉴权失败，uri={}", request.uri());
                writeUnauthorized(ctx);
                request.release(); // 手动释放，避免内存泄漏
                return;
            }
            // 鉴权成功：绑定 userId 到 channel，并登记在线
            ctx.channel().attr(USER_ID).set(userId);
            sessionManager.add(userId, ctx.channel());
            log.info("用户 {} 建立 WebSocket 连接，当前在线：{}", userId, sessionManager.onlineCount());
        }
        // 交给后面的 WebSocketServerProtocolHandler 完成握手
        ctx.fireChannelRead(msg);// 传递给下一个处理器
    }

    /**
     * 从 uri 的 query 参数里取 token
     */
    private String extractToken(String uri) {
        QueryStringDecoder decoder = new QueryStringDecoder(uri, StandardCharsets.UTF_8);
        Map<String, List<String>> params = decoder.parameters();
        List<String> tokens = params.get("token");
        return (tokens == null || tokens.isEmpty()) ? null : tokens.get(0);
    }

    /**
     * 根据 token 查 Redis，返回 userId；token 无效返回 null
     */
    private Long resolveUserId(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        String tokenKey = String.format(RedisConstants.TOKEN_KEY, token);
        String userIdStr = stringRedisTemplate.opsForValue().get(tokenKey);
        if (!StringUtils.hasText(userIdStr)) {
            return null;
        }
        return Long.valueOf(userIdStr);
    }

    /**
     * 回写 401 并关闭连接
     */
    private void writeUnauthorized(ChannelHandlerContext ctx) {
        FullHttpResponse response = new DefaultFullHttpResponse(// 回写 401 并关闭连接
                HttpVersion.HTTP_1_1,
                HttpResponseStatus.UNAUTHORIZED,
                Unpooled.copiedBuffer("Unauthorized", StandardCharsets.UTF_8)
        );
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/plain; charset=UTF-8");
        response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, response.content().readableBytes());
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("AuthHandler 异常", cause);
        ctx.close();
    }
}
