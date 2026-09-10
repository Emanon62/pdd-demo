package com.pdd.mapper;

import com.pdd.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FavoriteMapper {

    /**
     * 插入收藏记录
     */
    int insert(Favorite favorite);

    /**
     * 删除收藏记录
     */
    int deleteByUserIdAndProductId(@Param("userId") Long userId, @Param("productId") Long productId);

    /**
     * 查询是否已收藏
     */
    Favorite selectByUserIdAndProductId(@Param("userId") Long userId, @Param("productId") Long productId);

    /**
     * 查询用户全部收藏（Redis 未命中时回源）
     */
    List<Favorite> selectAllByUserId(@Param("userId") Long userId);

    /**
     * 分页查询用户收藏商品列表（关联商品表）
     */
    List<com.pdd.vo.FavoriteVO> selectPage(@Param("userId") Long userId,
                                            @Param("offset") int offset,
                                            @Param("limit") int limit);

    /**
     * 统计用户收藏商品数量
     */
    long countByUserId(@Param("userId") Long userId);
}
