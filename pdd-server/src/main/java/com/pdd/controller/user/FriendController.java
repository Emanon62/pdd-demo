package com.pdd.controller.user;

import com.pdd.dto.FriendApplyDTO;
import com.pdd.result.Result;
import com.pdd.service.FriendService;
import com.pdd.vo.FriendVO;
import com.pdd.vo.ViewFriendApplyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user/friend")
@Slf4j
@Tag(name = "好友相关", description = "好友相关接口")
public class FriendController {
    @Autowired
    private FriendService friendService;
    /**
     * 添加好友
     * @param phone 好友手机号
     */
    @PostMapping("/add/{phone}")
    @Operation(summary = "添加好友", description = "添加好友接口")
    public Result<Void> addFriend(@PathVariable String phone) {
        log.info("添加好友，手机号：{}", phone);
        return friendService.addFriend(phone);
    }
    /**
     * 同意或拒绝好友请求
     * @param friendApplyDTO 好友申请DTO
     */
    @PostMapping("/status")
    @Operation(summary = "同意或拒绝好友请求", description = "同意或拒绝好友请求接口")
    public Result<Void> friendRequestStatus(@RequestBody FriendApplyDTO friendApplyDTO) {
        log.info("同意或拒绝好友请求，状态：{}", friendApplyDTO.getStatus());
        return friendService.friendRequestStatus(friendApplyDTO);
    }

    /**
     * 查看好友请求列表
     */
    @GetMapping("/apply")
    @Operation(summary = "查看好友请求列表", description = "查看好友请求列表接口")
    public Result<List<ViewFriendApplyVO>> getFriendApplyList() {
        log.info("查看好友申请列表");
        return friendService.getFriendApplyList();
    }

    /**
     * 删除好友
     * @param phone 好友手机号
     */
    @DeleteMapping("/delete/{phone}")
    @Operation(summary = "删除好友", description = "删除好友接口")
    public Result<Void> deleteFriend(@PathVariable String phone) {
        log.info("删除好友，手机号：{}", phone);
        return friendService.deleteFriend(phone);
    }

    /**
     * 查看个人好友列表
     */
    @GetMapping("/list")
    @Operation(summary = "查看个人好友列表", description = "查看个人好友列表接口")
    public Result<List<FriendVO>> getFriendList() {
        log.info("查看个人好友列表");
        return friendService.getFriendList();
    }

    /**
     * 获取好友信息
     * @param phone 好友手机号
     */
    @GetMapping("/info/{phone}")
    @Operation(summary = "获取好友信息", description = "获取好友信息接口")
    public Result<FriendVO> getFriendInfo(@PathVariable String phone) {
        log.info("获取好友信息，手机号：{}", phone);
        return friendService.getFriendInfo(phone);
    }

    /**
     * 拉黑好友
     * @param phone 好友手机号
     */
    @PostMapping("/block/{phone}")
    @Operation(summary = "拉黑好友", description = "拉黑好友接口")
    public Result<Void> blockFriend(@PathVariable String phone) {
        log.info("拉黑好友，手机号：{}", phone);
        return friendService.blockFriend(phone);
    }
}
