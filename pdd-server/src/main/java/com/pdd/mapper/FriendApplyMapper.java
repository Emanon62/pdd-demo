package com.pdd.mapper;

import com.pdd.entity.UserFriendApply;
import com.pdd.vo.ViewFriendApplyVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FriendApplyMapper {
    /**
     * 根据申请人id和被申请人id查询好友申请
     * @param userId 申请人id
     * @param targetUserId 被申请人id
     */
    UserFriendApply queryByUserIdAndTargetUserId(@Param("userId") Long userId, @Param("targetUserId") Long targetUserId);
    /**
     * 插入好友申请
     * @param userFriendApply 好友申请
     */
    void insert(UserFriendApply userFriendApply);
    /**
     * 根据id更新好友申请
     */
    void updateById(UserFriendApply userFriendApply);
    /**
     * 根据被申请人id查询好友申请列表
     * @param targetUserId 被申请人id
     * @return 好友申请列表
     */
    List<ViewFriendApplyVO> getFriendApplyList(@Param("targetUserId") Long targetUserId);
}

