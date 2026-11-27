package com.pdd.service;

import com.pdd.dto.ChatMessageDTO;
import com.pdd.entity.ChatMessage;

import java.util.List;

public interface ChatMessageService {
    /**
     * 发送消息（带客户端消息id，用于消费端幂等）
     * @param clientMsgId 客户端消息id；重复投递时由唯一索引拦截
     * @return 落库后的消息id
     */
    Long sendChatMessage(Long senderId, ChatMessageDTO chatMessageDTO, String clientMsgId);

    /**
     * 拉取和好友的历史消息（游标分页，id 倒序）
     * @param userId 当前用户id
     * @param friendId 好友id
     * @param lastId 游标（上一页最早一条的 id），首次传 null
     * @param size 每页条数
     */
    List<ChatMessage> getHistory(Long userId, Long friendId, Long lastId, Integer size);
}
