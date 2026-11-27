package com.pdd.netty;

import com.pdd.mq.ChatMessageProducer;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolConfig;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Netty WebSocket 服务器（随 Spring 启动/关闭）
 * 独立端口，默认 8090，可通过 websocket.port 配置。
 *
 * Pipeline 顺序（数据流向）：
 *   HttpServerCodec                        —— HTTP 编解码（握手阶段用）
 *   → HttpObjectAggregator                 —— 把分块的 HTTP 请求聚合成 FullHttpRequest
 *   → AuthHandler                          —— 校验 token，绑定 userId
 *   → WebSocketServerProtocolHandler("/ws")—— 完成握手升级 + WebSocket 帧编解码
 *   → IdleStateHandler                     —— 空闲保活（60s 无读写发 Ping）
 *   → ChatMessageHandler                   —— 业务处理
 */
@Slf4j
@Component
public class NettyWebSocketServer implements SmartLifecycle {

    @Value("${websocket.port:8090}")
    private int port;

    private final StringRedisTemplate stringRedisTemplate;// Redis 模板
    private final ChatMessageProducer chatMessageProducer;// 消息生产者
    private final WebSocketSessionManager sessionManager;// 会话管理器

    private EventLoopGroup bossGroup;// 事件循环组，负责接收连接
    private EventLoopGroup workerGroup;// 事件循环组，负责处理连接上的 IO
    private Channel serverChannel;// 服务器通道
    private volatile boolean running = false;// 是否正在运行

    public NettyWebSocketServer(StringRedisTemplate stringRedisTemplate,
                                ChatMessageProducer chatMessageProducer,
                                WebSocketSessionManager sessionManager) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.chatMessageProducer = chatMessageProducer;
        this.sessionManager = sessionManager;
    }
    /**
     * 启动 Netty 服务器
     */
    @Override
    public void start() {
        // bossGroup 负责接收连接，workerGroup 负责处理连接上的 IO
        bossGroup = new NioEventLoopGroup(1);// 1个线程
        workerGroup = new NioEventLoopGroup();
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {// 初始化通道
                            ch.pipeline().addLast(
                                    new HttpServerCodec(),// HTTP 编解码（握手阶段用）
                                    new HttpObjectAggregator(64 * 1024),
                                    new AuthHandler(stringRedisTemplate, sessionManager),   // 校验 token，绑定 userId
                                    new WebSocketServerProtocolHandler(
                                            WebSocketServerProtocolConfig.newBuilder()
                                                    .websocketPath("/ws")
                                                    // 握手 URL 形如 /ws?token=xxx，需开启前缀匹配，否则 Netty 4.2 精确匹配会握手失败
                                                    .checkStartsWith(true)
                                                    .build()),
                                    new IdleStateHandler(0, 0, 60),
                                    new ChatMessageHandler(sessionManager, chatMessageProducer)// 业务处理
                            );
                        }
                    })
                    .childOption(ChannelOption.TCP_NODELAY, true)// 禁用 Nagle 算法
                    .option(ChannelOption.SO_BACKLOG, 128);// 配置等待连接队列的最大长度

            serverChannel = bootstrap.bind(port).sync().channel();
            running = true;
            log.info("Netty WebSocket 服务已启动，端口：{}", port);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            shutdown();
            throw new IllegalStateException("Netty 启动被中断", e);
        } catch (Exception e) {
            shutdown();
            throw new IllegalStateException("Netty 启动失败，端口可能被占用：" + port, e);
        }
    }

    @Override
    public void stop() {
        running = false;
        shutdown();
        log.info("Netty WebSocket 服务已停止");
    }
    /**
     * 停止 Netty 服务器
     */
    private void shutdown() {
        if (serverChannel != null) {
            serverChannel.close();
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
    }

    /**
     * 判断 Netty 服务器是否正在运行
     */
    @Override
    public boolean isRunning() {
        return running;
    }
}
