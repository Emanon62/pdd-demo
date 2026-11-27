package com.pdd.controller.user;

import com.pdd.context.BaseContext;
import com.pdd.dto.ChatMessageDTO;
import com.pdd.entity.ChatMessage;
import com.pdd.mq.ChatMessageProducer;
import com.pdd.result.Result;
import com.pdd.service.ChatMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user/chatMessage")
@Slf4j
@Tag(name = "用户聊天消息", description = "用户聊天消息相关接口")
public class ChatMessageController {
    @Autowired
    private ChatMessageService chatMessageService;
    @Autowired
    private ChatMessageProducer chatMessageProducer;

    /**
     * 发送消息给指定用户(只能发送给好友)
     * 与 WebSocket 链路一致：只投递 MQ，落库和推送由消费者异步完成，
     * 因此返回的是 clientMsgId（不是数据库消息 id）。
     */
    @PostMapping("/send")
    @Operation(summary = "发送消息", description = "发送消息给指定用户(只能发送给好友)")
    public Result<String> sendChatMessage(@RequestBody ChatMessageDTO chatMessageDTO) {
        log.info("发送消息：{}", chatMessageDTO);
        String clientMsgId = chatMessageProducer.send(
                BaseContext.getCurrentId(),
                chatMessageDTO.getReceiverId(),
                chatMessageDTO.getContent(),
                chatMessageDTO.getType());
        return Result.ok(clientMsgId);
    }
    /**
     * 拉取和好友的历史消息（游标分页：首次不传 lastId，之后传当前最早一条的 id）
     */
    @GetMapping("/history")
    @Operation(summary = "拉取历史消息", description = "拉取和好友的历史消息（游标分页：首次不传 lastId，之后传当前最早一条的 id）")
    public Result<List<ChatMessage>> getHistory(@RequestParam Long friendId,
                                                @RequestParam(required = false) Long lastId,
                                                @RequestParam(defaultValue = "20") Integer size) {
        log.info("拉取历史消息，friendId={}, lastId={}, size={}", friendId, lastId, size);
        List<ChatMessage> list = chatMessageService.getHistory(BaseContext.getCurrentId(), friendId, lastId, size);
        return Result.ok(list);
    }
}
