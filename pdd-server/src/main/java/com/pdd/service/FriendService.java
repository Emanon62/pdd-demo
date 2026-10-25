package com.pdd.service;

import com.pdd.dto.FriendApplyDTO;
import com.pdd.result.Result;
import com.pdd.vo.FriendVO;
import com.pdd.vo.ViewFriendApplyVO;

import java.util.List;

public interface FriendService {
    /**
     * 添加好友
     * @param phone 好友手机号
     */
    Result<Void> addFriend(String phone);
    /**
     * 好友请求状态
     * @param friendApplyDTO 好友申请DTO
     */
    Result<Void> friendRequestStatus(FriendApplyDTO friendApplyDTO);
    /**
     * 查看好友请求列表
     * @return 好友请求列表
     */
    Result<List<ViewFriendApplyVO>> getFriendApplyList();
    /**
     * 删除好友
     * @param phone 好友手机号
     */
    Result<Void> deleteFriend(String phone);
    /**
     * 查看个人好友列表
     * @return 好友列表
     */
    Result<List<FriendVO>> getFriendList();
    /**
     * 获取好友信息
     * @param phone 好友手机号
     */
    Result<FriendVO> getFriendInfo(String phone);
    /**
     * 拉黑好友
     * @param phone 好友手机号
     */
    Result<Void> blockFriend(String phone);
}
