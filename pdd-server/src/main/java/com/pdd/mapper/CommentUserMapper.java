package com.pdd.mapper;

import com.pdd.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CommentUserMapper {

    /**
     * 插入商品评价
     */
    int insert(Comment comment);

    /**
     * 分页查询商品的顶级评价（parent_id=0）
     */
    List<Comment> selectPage(@Param("productId") Long productId,
                             @Param("offset") int offset,
                             @Param("limit") int limit);

    /**
     * 统计商品的顶级评价数量
     */
    long countByProductId(@Param("productId") Long productId);

    /**
     * 根据顶级评价ID列表批量查询回复
     */
    List<Comment> selectRepliesByParentIds(@Param("parentIds") List<Long> parentIds);
}
