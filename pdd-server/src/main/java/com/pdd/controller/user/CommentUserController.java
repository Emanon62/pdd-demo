package com.pdd.controller.user;

import com.pdd.dto.CommentDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.service.CommentUserService;
import com.pdd.vo.CommentPublishVO;
import com.pdd.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/user/comment")
@Tag(name = "用户评价", description = "用户评价相关接口")

public class CommentUserController {

    @Autowired
    private CommentUserService commentUserService;

    /**
     * 发表商品评价
     */
    @PostMapping
    @Operation(summary = "发表商品评价", description = "发表商品评价")
    public Result<CommentPublishVO> publishComment(@RequestBody CommentDTO commentDTO) {
        log.info("发表商品评价：{}", commentDTO);
        CommentPublishVO vo = commentUserService.publishComment(commentDTO);
        Result<CommentPublishVO> result = Result.okWithMessage("评价发表成功");
        result.setData(vo);
        return result;
    }

    /**
     * 分页查询商品评价列表（无需登录）
     */
    @GetMapping("/list/{productId}")
    @Operation(summary = "分页查询商品评价列表（无需登录）", description = "分页查询商品评价列表（无需登录）")
    public Result<PageResult<CommentVO>> getCommentList(@PathVariable Long productId,
                                                        @RequestParam(defaultValue = "1") Integer page,
                                                        @RequestParam(defaultValue = "10") Integer size) {
        log.info("分页查询评价列表：productId={}, page={}, size={}", productId, page, size);
        return commentUserService.getCommentList(productId, page, size);
    }
}
