package com.pdd.service.Impl;

import com.pdd.dto.ChatMessageDTO;
import com.pdd.entity.ChatMessage;
import com.pdd.entity.UserFriend;
import com.pdd.exception.BizException;
import com.pdd.mapper.ChatMessageMapper;
import com.pdd.mapper.FriendMapper;
import com.pdd.service.ChatMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChatMessageServiceImpl implements ChatMessageService {
    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Autowired
    private FriendMapper friendMapper;

    /**
     * 发送消息（带客户端消息id，用于消费端幂等）
     * @param clientMsgId 客户端消息id；重复投递时由唯一索引拦截
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long sendChatMessage(Long senderId, ChatMessageDTO chatMessageDTO, String clientMsgId) {
        Long receiverId = chatMessageDTO.getReceiverId();//接收方id
        String content = chatMessageDTO.getContent();
        Integer type = chatMessageDTO.getType();

        //1.基本校验
        if (receiverId == null) {
            throw new BizException("接收方不能为空");
        }
        if (receiverId.equals(senderId)) {
            throw new BizException("不能给自己发消息");
        }
        if (content == null || content.isBlank()) {
            throw new BizException("消息内容不能为空");
        }

        //2.判断对方是否为好友，且未被拉黑
        UserFriend userFriend = friendMapper.queryByUserIdAndFriendId(senderId, receiverId);
        if (userFriend == null) {
            throw new BizException("对方不是您的好友");
        }
        if (userFriend.getStatus() != null && userFriend.getStatus() == 1) {
            throw new BizException("您已拉黑对方，无法发送消息");
        }

        //3.落库
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setSenderId(senderId);
        chatMessage.setReceiverId(receiverId);
        chatMessage.setType(type == null ? 0 : type);
        chatMessage.setContent(content);
        chatMessage.setStatus(0);//未读
        chatMessage.setSenderDeleted(0);//发送者未删除
        chatMessage.setReceiverDeleted(0);//接收者未删除
        chatMessage.setClientMsgId(clientMsgId);//客户端消息id（唯一索引，用于幂等）
        chatMessage.setCreateTime(LocalDateTime.now());
        chatMessageMapper.insert(chatMessage);
        return chatMessage.getId();
    }

    /**
     * 拉取历史消息（游标分页）
     */
    @Override
    public List<ChatMessage> getHistory(Long userId, Long friendId, Long lastId, Integer size) {
        // 限制单页最大条数，避免前端传入过大的 size
        int s = (size == null || size < 1) ? 20 : Math.min(size, 100);
        return chatMessageMapper.queryHistory(userId, friendId, lastId, s);
    }
}
