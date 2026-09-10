package com.pdd.service;


import com.pdd.dto.FavoriteDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.vo.FavoriteVO;

public interface FavoriteService {
    /**
     * 收藏商品
     */
    Result<Void> addFavorite(FavoriteDTO favoriteDTO);

    /**
     * 取消收藏
     */
    Result<Void> removeFavorite(FavoriteDTO favoriteDTO);

    /**
     * 分页查询收藏商品列表
     */
    Result<PageResult<FavoriteVO>> getFavoriteList(Integer page, Integer size);
}
