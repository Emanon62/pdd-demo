package com.pdd.service;

import com.pdd.dto.CommentDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.vo.CommentPublishVO;
import com.pdd.vo.CommentVO;

public interface CommentUserService {
    /**
     * 发表商品评价
     */
    CommentPublishVO publishComment(CommentDTO commentDTO);

    /**
     * 分页查询商品评价列表（含前3条回复）
     */
    Result<PageResult<CommentVO>> getCommentList(Long productId, Integer page, Integer size);
}
