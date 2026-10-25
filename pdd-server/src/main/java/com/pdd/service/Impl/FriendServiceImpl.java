package com.pdd.service.Impl;

import com.pdd.context.BaseContext;
import com.pdd.dto.FriendApplyDTO;
import com.pdd.entity.User;
import com.pdd.entity.UserFriend;
import com.pdd.entity.UserFriendApply;
import com.pdd.mapper.FriendApplyMapper;
import com.pdd.mapper.FriendMapper;
import com.pdd.mapper.UserMapper;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.FriendService;
import com.pdd.vo.FriendVO;
import com.pdd.vo.ViewFriendApplyVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class FriendServiceImpl implements FriendService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private FriendMapper friendMapper;
    @Autowired
    private FriendApplyMapper friendApplyMapper;

    /**
     * 添加好友
     * @param phone 好友手机号
     */
    @Override
    public Result<Void> addFriend(String phone) {
        // 申请人（当前用户）
        Long applyUserId = BaseContext.getCurrentId();

        // 1.校验目标用户是否存在
        User friendUser = userMapper.queryByPhone(phone);
        if (friendUser == null) {
            return Result.error(ResultCode.BAD_REQUEST, "该账号不存在");
        }
        Long targetUserId = friendUser.getId(); // 被申请人

        // 2.不能添加自己
        if (applyUserId.equals(targetUserId)) {
            return Result.error(ResultCode.BAD_REQUEST, "不能添加自己为好友");
        }

        // 3.判断是否已经是好友（好友关系双向存储，查一个方向即可，这里两个方向都兜底）
        if (friendMapper.queryByUserIdAndFriendId(applyUserId, targetUserId) != null) {
            return Result.error(ResultCode.BAD_REQUEST, "你们已经是好友");
        }

        // 4.判断是否已存在待处理的申请（避免对方也发过申请，两个方向都查）
        if (friendApplyMapper.queryByUserIdAndTargetUserId(applyUserId, targetUserId) != null
                || friendApplyMapper.queryByUserIdAndTargetUserId(targetUserId, applyUserId) != null) {
            return Result.error(ResultCode.BAD_REQUEST, "已有待处理的好友申请");
        }

        UserFriendApply userFriendApply = new UserFriendApply();
        userFriendApply.setApplyUserId(applyUserId);//添加申请人id
        userFriendApply.setTargetUserId(targetUserId);//添加被申请人id
        userFriendApply.setStatus(0);//添加申请状态 0:未处理 1:同意 2:拒绝
        userFriendApply.setDeleteStatus(0);//添加删除状态 0:正常 1:删除
        userFriendApply.setCreateTime(LocalDateTime.now());//添加申请时间
        userFriendApply.setUpdateTime(LocalDateTime.now());//添加更新时间
        friendApplyMapper.insert(userFriendApply);//添加好友申请
        return Result.okWithMessage("好友申请已发送");
    }
    /**
     * 处理好友申请：同意或拒绝
     * @param friendApplyDTO 好友申请DTO（status: 1同意 2拒绝；accountNo: 申请人的账号）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> friendRequestStatus(FriendApplyDTO friendApplyDTO) {
        Integer status = friendApplyDTO.getStatus(); // 获取好友申请状态
        if (status == null || (status != 1 && status != 2)) {
            return Result.error(ResultCode.BAD_REQUEST, "非法的申请状态");
        }

        // 被申请人（当前用户，即接收申请的一方）
        Long targetUserId = BaseContext.getCurrentId();

        // 申请人（发起申请的一方）
        User applyUser = userMapper.queryByPhone(friendApplyDTO.getPhone());
        if (applyUser == null) {
            return Result.error(ResultCode.BAD_REQUEST, "该账号不存在");
        }
        Long applyUserId = applyUser.getId();

        // 1.查看是否有待处理的好友申请（申请人为 applyUser，被申请人为当前用户）
        UserFriendApply userFriendApply =
                friendApplyMapper.queryByUserIdAndTargetUserId(applyUserId, targetUserId);
        if (userFriendApply == null || userFriendApply.getStatus() != 0) {
            return Result.error(ResultCode.BAD_REQUEST, "没有待处理的好友申请");
        }

        // 2.更新好友申请状态
        userFriendApply.setStatus(status);
        userFriendApply.setDeleteStatus(1);
        userFriendApply.setUpdateTime(LocalDateTime.now());
        friendApplyMapper.updateById(userFriendApply);

        // 3.同意则建立双向好友关系
        if (status == 1) {
            addFriendRelation(applyUserId, targetUserId);
        }
        return Result.okWithMessage(status == 1 ? "已同意好友申请" : "已拒绝好友申请");
    }
    /**
     * 获取好友申请列表
     */
    @Override
    public Result<List<ViewFriendApplyVO>> getFriendApplyList() {
        Long targetUserId = BaseContext.getCurrentId();
        List<ViewFriendApplyVO> friendApplyList = friendApplyMapper.getFriendApplyList(targetUserId);
        return Result.ok(friendApplyList == null ? List.of() : friendApplyList);
    }

    /**
     * 删除好友：双向删除好友关系
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> deleteFriend(String phone) {
        Long userId = BaseContext.getCurrentId();

        User friendUser = userMapper.queryByPhone(phone);
        if (friendUser == null) {
            return Result.error(ResultCode.BAD_REQUEST, "该账号不存在");
        }
        Long friendId = friendUser.getId();

        if (friendMapper.queryByUserIdAndFriendId(userId, friendId) == null) {
            return Result.error(ResultCode.BAD_REQUEST, "你们不是好友");
        }

        friendMapper.deleteFriend(userId, friendId);
        friendMapper.deleteFriend(friendId, userId);
        return Result.okWithMessage("删除好友成功");
    }

    /**
     * 查看个人好友列表（仅未拉黑）
     */
    @Override
    public Result<List<FriendVO>> getFriendList() {
        Long userId = BaseContext.getCurrentId();
        List<FriendVO> friendList = friendMapper.queryFriendList(userId);
        return Result.ok(friendList == null ? List.of() : friendList);
    }

    /**
     * 获取好友信息
     */
    @Override
    public Result<FriendVO> getFriendInfo(String phone) {
        User friendUser = userMapper.queryByPhone(phone);
        if (friendUser == null) {
            return Result.error(ResultCode.BAD_REQUEST, "该账号不存在");
        }
        FriendVO friendVO = new FriendVO();
        friendVO.setId(friendUser.getId());
        friendVO.setPhone(friendUser.getPhone());
        friendVO.setUsername(friendUser.getUsername());
        friendVO.setAvatar(friendUser.getAvatar());
        friendVO.setGender(friendUser.getGender());
        return Result.ok(friendVO);
    }

    /**
     * 拉黑好友：将当前用户指向好友的关系置为拉黑状态
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> blockFriend(String phone) {
        Long userId = BaseContext.getCurrentId();

        User friendUser = userMapper.queryByPhone(phone);
        if (friendUser == null) {
            return Result.error(ResultCode.BAD_REQUEST, "该账号不存在");
        }
        Long friendId = friendUser.getId();

        if (friendMapper.queryByUserIdAndFriendId(userId, friendId) == null) {
            return Result.error(ResultCode.BAD_REQUEST, "你们不是好友");
        }

        friendMapper.updateStatus(userId, friendId, 1);
        return Result.okWithMessage("已拉黑该好友");
    }

    /**
     * 建立双向好友关系
     */
    private void addFriendRelation(Long userIdA, Long userIdB) {
        LocalDateTime now = LocalDateTime.now();
        UserFriend relationA = new UserFriend();
        relationA.setUserId(userIdA);
        relationA.setFriendId(userIdB);
        relationA.setStatus(0);
        relationA.setCreateTime(now);
        relationA.setUpdateTime(now);
        friendMapper.addFriend(relationA);

        UserFriend relationB = new UserFriend();
        relationB.setUserId(userIdB);
        relationB.setFriendId(userIdA);
        relationB.setStatus(0);
        relationB.setCreateTime(now);
        relationB.setUpdateTime(now);
        friendMapper.addFriend(relationB);
        log.info("建立好友关系成功：{} <-> {}", userIdA, userIdB);
    }

}
