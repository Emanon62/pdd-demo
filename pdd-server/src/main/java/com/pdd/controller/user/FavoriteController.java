package com.pdd.controller.user;

import com.pdd.dto.FavoriteDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.service.FavoriteService;
import com.pdd.vo.FavoriteVO;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/user/favorite")
@Tag(name = "用户收藏", description = "用户收藏相关接口")

public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    /**
     * 收藏商品
     */
    @PostMapping("/add")
    @Operation(summary = "收藏商品", description = "收藏商品")
    public Result<Void> addFavorite(@RequestBody FavoriteDTO favoriteDTO) {
        log.info("收藏商品: {}", favoriteDTO);
        return favoriteService.addFavorite(favoriteDTO);
    }

    /**
     * 取消收藏
     */
    @PostMapping("/remove")
    @Operation(summary = "取消收藏", description = "取消收藏")
    public Result<Void> removeFavorite(@RequestBody FavoriteDTO favoriteDTO) {
        log.info("取消收藏: {}", favoriteDTO);
        return favoriteService.removeFavorite(favoriteDTO);
    }

    /**
     * 分页查询收藏商品列表
     */
    @GetMapping("/list")
    @Operation(summary = "分页查询收藏商品列表", description = "分页查询收藏商品列表")
    public Result<PageResult<FavoriteVO>> getFavoriteList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        log.info("查询收藏列表: page={}, size={}", page, size);
        return favoriteService.getFavoriteList(page, size);
    }
}
