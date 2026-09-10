package com.pdd.service.Impl;

import com.pdd.constant.RedisConstants;
import com.pdd.context.BaseContext;
import com.pdd.dto.FavoriteDTO;
import com.pdd.entity.Favorite;
import com.pdd.entity.Product;
import com.pdd.mapper.FavoriteMapper;
import com.pdd.mapper.ProductMapper;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.FavoriteService;
import com.pdd.vo.FavoriteVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class FavoriteServiceImpl implements FavoriteService {

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private FavoriteMapper favoriteMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 收藏商品
     */
    @Override
    public Result<Void> addFavorite(FavoriteDTO favoriteDTO) {
        Long productId = favoriteDTO.getProductId();
        Long userId = BaseContext.getCurrentId();

        // 1. 检查商品是否存在
        String detailKey = String.format(RedisConstants.PRODUCT_DETAIL_KEY, productId);
        String productJson = stringRedisTemplate.opsForValue().get(detailKey);
        if (productJson == null) {
            Product product = productMapper.selectById(productId);
            if (product == null) {
                return Result.error(ResultCode.NOT_FOUND, "商品不存在或已下架");
            }
        } else if ("NULL".equals(productJson)) {
            return Result.error(ResultCode.NOT_FOUND, "商品不存在或已下架");
        }

        // 2. 先查 Redis 是否已收藏
        String favoriteKey = String.format(RedisConstants.FAVORITE_KEY, userId);
        Boolean exists = stringRedisTemplate.opsForSet().isMember(favoriteKey, productId.toString());
        if (Boolean.TRUE.equals(exists)) {
            return Result.error(ResultCode.CONFLICT, "已收藏，无需重复操作");
        }

        // 3. Redis 未命中，查数据库
        Favorite exist = favoriteMapper.selectByUserIdAndProductId(userId, productId);
        if (exist != null) {
            // DB 有但 Redis 漏了，补回缓存
            stringRedisTemplate.opsForSet().add(favoriteKey, productId.toString());
            stringRedisTemplate.expire(favoriteKey, Duration.ofHours(72)); // 设置缓存有效期为 72 小时
            return Result.error(ResultCode.CONFLICT, "已收藏，无需重复操作");
        }

        // 4. 写入数据库
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setProductId(productId);
        favorite.setCreateTime(LocalDateTime.now());
        favoriteMapper.insert(favorite);

        // 5. 同步 Redis
        stringRedisTemplate.opsForSet().add(favoriteKey, productId.toString());
        stringRedisTemplate.expire(favoriteKey, Duration.ofHours(72)); // 设置缓存有效期为 72 小时
        log.info("收藏成功: userId={}, productId={}", userId, productId);
        return Result.ok();
    }

    /**
     * 取消收藏
     */
    @Override
    public Result<Void> removeFavorite(FavoriteDTO favoriteDTO) {
        Long productId = favoriteDTO.getProductId();
        Long userId = BaseContext.getCurrentId();

        // 1. 先查 Redis 是否已收藏
        String favoriteKey = String.format(RedisConstants.FAVORITE_KEY, userId);
        Boolean exists = stringRedisTemplate.opsForSet().isMember(favoriteKey, productId.toString());
        if (Boolean.FALSE.equals(exists)) {
            // 2. Redis 未命中，查数据库
            Favorite exist = favoriteMapper.selectByUserIdAndProductId(userId, productId);
            if (exist == null) {
                return Result.error(ResultCode.CONFLICT, "未收藏，无需取消");
            }
        }

        // 3. 删除数据库记录
        favoriteMapper.deleteByUserIdAndProductId(userId, productId);

        // 4. 同步 Redis
        stringRedisTemplate.opsForSet().remove(favoriteKey, productId.toString());

        log.info("取消收藏: userId={}, productId={}", userId, productId);
        return Result.ok();
    }

    /**
     * 分页查询收藏商品列表
     */
    @Override
    public Result<PageResult<FavoriteVO>> getFavoriteList(Integer page, Integer size) {
        Long userId = BaseContext.getCurrentId();
        String favoriteKey = String.format(RedisConstants.FAVORITE_KEY, userId);

        // 1. 先查 Redis 缓存
        Long cachedSize = stringRedisTemplate.opsForSet().size(favoriteKey);
        boolean cacheHit = cachedSize != null && cachedSize > 0;

        // 2. Redis 未命中，回源 DB 并重建缓存
        if (!cacheHit) {
            List<Favorite> allFavorites = favoriteMapper.selectAllByUserId(userId);
            if (allFavorites != null && !allFavorites.isEmpty()) {
                for (Favorite f : allFavorites) {
                    stringRedisTemplate.opsForSet().add(favoriteKey, f.getProductId().toString());
                    stringRedisTemplate.expire(favoriteKey, Duration.ofHours(72)); // 设置缓存有效期为 72 小时
                }
                log.info("收藏缓存重建: userId={}, count={}", userId, allFavorites.size());
            }
        }

        // 3. 查询 DB 获取分页数据（JOIN 商品表拿详情）
        int offset = (page - 1) * size;
        //todo 优化：直接从 Redis 中获取总数，避免回源 DB
        long total = favoriteMapper.countByUserId(userId);// 统计用户收藏商品数量
        List<FavoriteVO> records = favoriteMapper.selectPage(userId, offset, size);

        int pages = (int) Math.ceil((double) total / size);
        PageResult<FavoriteVO> pageResult = new PageResult<>(total, pages, page, size, records);
        return Result.ok(pageResult);
    }


}
