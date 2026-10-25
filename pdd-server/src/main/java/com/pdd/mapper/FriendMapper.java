package com.pdd.mapper;

import com.pdd.entity.UserFriend;
import com.pdd.vo.FriendVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FriendMapper {
    /**
     * 查询用户是否已添加好友
     */
    UserFriend queryByUserIdAndFriendId(@Param("userId") Long userId, @Param("friendId") Long friendId);
    /**
     * 添加好友
     */
    void addFriend(UserFriend userFriend);
    /**
     * 查询个人好友列表（仅未拉黑）
     */
    List<FriendVO> queryFriendList(@Param("userId") Long userId);
    /**
     * 删除好友关系
     */
    void deleteFriend(@Param("userId") Long userId, @Param("friendId") Long friendId);
    /**
     * 更新好友关系状态（拉黑/取消拉黑）
     */
    void updateStatus(@Param("userId") Long userId, @Param("friendId") Long friendId, @Param("status") Integer status);
}
