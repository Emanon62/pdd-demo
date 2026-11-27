package com.pdd.netty;

import io.netty.channel.Channel;
import io.netty.channel.ChannelId;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线会话管理：维护 userId 与 Channel 的双向映射
 * 注意：目前一个用户只保留一个连接（后登录的会顶掉先前的），
 *      以后要多端登录可以改成 Map<Long, Set<Channel>>
 * 交给 Spring 管理，MQ 消费者才能拿到「本地在线连接」做推送。
 */
@Component
public class WebSocketSessionManager {

    private final ConcurrentHashMap<Long, Channel> userIdToChannel = new ConcurrentHashMap<>();// userId -> channel
    private final ConcurrentHashMap<ChannelId, Long> channelToUserId = new ConcurrentHashMap<>();// channel -> userId

    /**
     * 上线：登记 userId 对应的 channel
     */
    public void add(Long userId, Channel channel) {
        userIdToChannel.put(userId, channel);
        channelToUserId.put(channel.id(), userId);
    }

    /**
     * 下线：移除该 channel 的映射
     */
    public void remove(Channel channel) {
        Long userId = channelToUserId.remove(channel.id());
        if (userId != null) {
            // 只有当 userId 当前指向的还是这个 channel 时才移除，避免误删新连接
            userIdToChannel.remove(userId, channel);
        }
    }

    /**
     * 根据 userId 拿到在线 channel，不在线返回 null
     */
    public Channel getChannel(Long userId) {
        return userIdToChannel.get(userId);
    }

    /**
     * 判断某用户是否在线
     */
    public boolean isOnline(Long userId) {
        return userIdToChannel.containsKey(userId);
    }

    /**
     * 当前在线人数
     */
    public int onlineCount() {
        return userIdToChannel.size();
    }
}
