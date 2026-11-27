package com.pdd.mapper;

import com.pdd.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatMessageMapper {
    /**
     * 插入消息
     */
    void insert(ChatMessage chatMessage);

    /**
     * 查询两个人之间的历史消息（游标分页：id 倒序，过滤掉各自删除的）
     * @param lastId 游标，查比该 id 更早的消息；为 null 时查最新一页
     */
    List<ChatMessage> queryHistory(@Param("userId") Long userId,
                                   @Param("friendId") Long friendId,
                                   @Param("lastId") Long lastId,
                                   @Param("size") int size);
}
