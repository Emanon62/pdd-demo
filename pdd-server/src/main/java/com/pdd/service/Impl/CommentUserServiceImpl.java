package com.pdd.service.Impl;

import cn.hutool.core.lang.TypeReference;
import cn.hutool.json.JSONUtil;
import com.pdd.constant.RedisConstants;
import com.pdd.context.BaseContext;
import com.pdd.dto.CommentDTO;
import com.pdd.entity.Comment;
import com.pdd.entity.Order;
import com.pdd.entity.OrderItem;
import com.pdd.entity.User;
import com.pdd.mapper.CommentUserMapper;
import com.pdd.mapper.OrderItemMapper;
import com.pdd.mapper.OrderUserMapper;
import com.pdd.mapper.UserMapper;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.service.CommentUserService;
import com.pdd.vo.CommentPublishVO;
import com.pdd.vo.CommentVO;
import com.pdd.vo.ReplyVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CommentUserServiceImpl implements CommentUserService {

    /** 空值占位符（防缓存穿透） */
    private static final String NULL_PLACEHOLDER = "NULL";
    /** 击穿锁最大等待时间 */
    private static final long LOCK_WAIT = 3L;
    /** 击穿锁自动释放时间 */
    private static final long LOCK_LEASE = 10L;

    @Autowired
    private CommentUserMapper commentUserMapper;
    @Autowired
    private OrderUserMapper orderUserMapper;
    @Autowired
    private OrderItemMapper orderItemMapper;
    @Autowired
    private UserMapper userMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private RedissonClient redissonClient;

    /**
     * 发表商品评价
     */
    @Override
    public CommentPublishVO publishComment(CommentDTO commentDTO) {
        Long userId = BaseContext.getCurrentId();

        //1. 对参数进行校验
        if (commentDTO == null) {
            throw new IllegalArgumentException("评论DTO不能为空");
        }
        if (commentDTO.getOrderId() == null) {
            throw new IllegalArgumentException("订单ID不能为空");
        }
        if (commentDTO.getProductId() == null) {
            throw new IllegalArgumentException("商品ID不能为空");
        }
        if (commentDTO.getStar() == null || commentDTO.getStar() < 1 || commentDTO.getStar() > 5) {
            throw new IllegalArgumentException("评分星级必须在1~5之间");
        }
        if (commentDTO.getContent() != null && commentDTO.getContent().length() > 500) {
            throw new IllegalArgumentException("评价文字内容不能超过500字");
        }

        //2. 订单校验：存在 + 归属 + 已完成(status=2)
        Order order = orderUserMapper.selectById(commentDTO.getOrderId());
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }
        if (!userId.equals(order.getUserId())) {
            throw new IllegalArgumentException("无权评价该订单");
        }
        if (order.getStatus() == null || order.getStatus() != 2) {
            throw new IllegalArgumentException("订单状态必须为已完成才能评价");
        }

        //3. 校验商品属于该订单（不信前端传的 productId）
        OrderItem orderItem = orderItemMapper.selectByOrderIdAndProductId(commentDTO.getOrderId(), commentDTO.getProductId());
        if (orderItem == null) {
            throw new IllegalArgumentException("订单中无该商品");
        }

        //4. 组装评价并插入
        Comment comment = new Comment();
        comment.setProductId(commentDTO.getProductId());
        comment.setUserId(userId);
        comment.setParentId(0L);// 顶级评价
        comment.setOrderId(commentDTO.getOrderId());
        comment.setOrderNo(order.getOrderNo());
        comment.setStar(commentDTO.getStar());
        comment.setContent(commentDTO.getContent());
        comment.setImages(commentDTO.getImages() == null || commentDTO.getImages().length == 0
                ? null : JSONUtil.toJsonStr(commentDTO.getImages()));
        comment.setCreateTime(LocalDateTime.now());
        comment.setDeleted(0);
        commentUserMapper.insert(comment);

        //5. 删除该商品所有评论列表缓存（新评论要能立刻被看到）
        evictCommentListCache(commentDTO.getProductId());

        //6. 返回
        CommentPublishVO vo = new CommentPublishVO();
        vo.setId(comment.getId());
        return vo;
    }

    /**
     * 分页查询商品评价列表（缓存评论本体，回复每次现查）
     */
    @Override
    public Result<PageResult<CommentVO>> getCommentList(Long productId, Integer page, Integer size) {
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;

        String cacheKey = String.format(RedisConstants.COMMENT_LIST_KEY, productId, page, size);
        String lockKey = String.format(RedisConstants.COMMENT_LOCK_KEY, productId, page, size);

        // ========== 1. 查缓存（防穿透：空值也缓存） ==========
        String cachedJson = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cachedJson != null) {
            if (NULL_PLACEHOLDER.equals(cachedJson)) {
                log.debug("命中评论列表空值缓存: productId={}, page={}", productId, page);
                return Result.ok(emptyPage(page, size));
            }
            log.debug("评论列表命中缓存: productId={}, page={}", productId, page);
            PageResult<CommentVO> cached = JSONUtil.toBean(cachedJson, new TypeReference<PageResult<CommentVO>>() {}, false);
            fillReplies(cached.getRecords());
            return Result.ok(cached);
        }

        // ========== 2. 未命中 → 加分布式锁防击穿 ==========
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(LOCK_WAIT, LOCK_LEASE, TimeUnit.SECONDS)) {
                try {
                    // 双重检查：可能其他线程已经重建了缓存
                    cachedJson = stringRedisTemplate.opsForValue().get(cacheKey);
                    if (cachedJson != null) {
                        if (NULL_PLACEHOLDER.equals(cachedJson)) {
                            return Result.ok(emptyPage(page, size));
                        }
                        PageResult<CommentVO> cached = JSONUtil.toBean(cachedJson, new TypeReference<PageResult<CommentVO>>() {}, false);
                        fillReplies(cached.getRecords());
                        return Result.ok(cached);
                    }

                    // 查库构建（只构建评论本体，不含回复）
                    PageResult<CommentVO> pageResult = buildCommentPage(productId, page, size);

                    // 空结果 → 缓存空值防穿透
                    if (pageResult.getTotal() == 0) {
                        stringRedisTemplate.opsForValue().set(cacheKey, NULL_PLACEHOLDER, RedisConstants.COMMENT_NULL_TTL, TimeUnit.SECONDS);
                        log.debug("已缓存评论列表空值: productId={}, page={}", productId, page);
                        return Result.ok(pageResult);
                    }

                    // 正常结果 → 写缓存（回复不缓存），TTL 加随机偏移防雪崩
                    long ttl = RedisConstants.COMMENT_LIST_TTL + ThreadLocalRandom.current().nextLong(RedisConstants.COMMENT_LIST_TTL_JITTER);
                    stringRedisTemplate.opsForValue().set(cacheKey, JSONUtil.toJsonStr(pageResult), ttl, TimeUnit.SECONDS);
                    log.debug("评论列表已写入缓存: productId={}, page={}, ttl={}s", productId, page, ttl);

                    // 再填充回复后返回
                    fillReplies(pageResult.getRecords());
                    return Result.ok(pageResult);
                } finally {
                    lock.unlock();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("获取评论列表分布式锁被中断: productId={}, page={}", productId, page);
        }

        // ========== 3. 锁获取失败 → 降级直查 DB ==========
        log.warn("获取评论列表分布式锁超时，降级直查DB: productId={}, page={}", productId, page);
        PageResult<CommentVO> pageResult = buildCommentPage(productId, page, size);
        fillReplies(pageResult.getRecords());
        return Result.ok(pageResult);
    }

    /**
     * 从 DB 构建评论分页（只含评论本体，不含回复）
     */
    private PageResult<CommentVO> buildCommentPage(Long productId, Integer page, Integer size) {
        int offset = (page - 1) * size;
        List<Comment> comments = commentUserMapper.selectPage(productId, offset, size);
        long total = commentUserMapper.countByProductId(productId);

        // 批量查评论作者
        List<Long> userIds = comments.stream().map(Comment::getUserId).distinct().collect(Collectors.toList());
        Map<Long, User> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectByIds(userIds);
            users.forEach(u -> userMap.put(u.getId(), u));
        }

        List<CommentVO> records = new ArrayList<>();
        for (Comment c : comments) {
            CommentVO vo = new CommentVO();
            vo.setId(c.getId());
            vo.setUserId(c.getUserId());
            User author = userMap.get(c.getUserId());
            vo.setUsername(author != null ? author.getUsername() : "");
            vo.setAvatar(author != null ? author.getAvatar() : "");
            vo.setStar(c.getStar());
            vo.setContent(c.getContent());
            vo.setImages(parseImages(c.getImages()));
            vo.setCreateTime(c.getCreateTime());
            records.add(vo);
        }

        int pages = (int) Math.ceil((double) total / size);
        return new PageResult<>(total, pages, page, size, records);
    }

    /**
     * 为当前页评论填充回复（回复现查，不入缓存）
     */
    private void fillReplies(List<CommentVO> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> commentIds = records.stream().map(CommentVO::getId).collect(Collectors.toList());
        List<Comment> replies = commentUserMapper.selectRepliesByParentIds(commentIds);

        // 收集回复作者 + 被回复人的 userId
        List<Long> userIds = new ArrayList<>();
        replies.forEach(r -> {
            userIds.add(r.getUserId());
            if (r.getReplyToUserId() != null) {
                userIds.add(r.getReplyToUserId());
            }
        });
        Map<Long, User> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectByIds(userIds.stream().distinct().collect(Collectors.toList()));
            users.forEach(u -> userMap.put(u.getId(), u));
        }

        // 回复按 parent_id 分组
        Map<Long, List<Comment>> replyMap = new HashMap<>();
        for (Comment r : replies) {
            replyMap.computeIfAbsent(r.getParentId(), k -> new ArrayList<>()).add(r);
        }

        for (CommentVO vo : records) {
            List<Comment> rs = replyMap.getOrDefault(vo.getId(), Collections.emptyList());
            vo.setReplyCount(rs.size());
            vo.setReplies(rs.stream().limit(3).map(r -> toReplyVO(r, userMap)).collect(Collectors.toList()));
        }
    }

    /**
     * 解析 images JSON 字符串 → List<String>，异常返回空列表
     */
    private List<String> parseImages(String json) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return JSONUtil.toList(json, String.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /**
     * 回复实体 → ReplyVO
     */
    private ReplyVO toReplyVO(Comment reply, Map<Long, User> userMap) {
        ReplyVO vo = new ReplyVO();
        vo.setId(reply.getId());
        vo.setUserId(reply.getUserId());
        User author = userMap.get(reply.getUserId());
        vo.setUsername(author != null ? author.getUsername() : "");
        vo.setAvatar(author != null ? author.getAvatar() : "");
        vo.setContent(reply.getContent());
        vo.setImages(parseImages(reply.getImages()));
        vo.setReplyToId(reply.getReplyToId());
        vo.setReplyToUserId(reply.getReplyToUserId());
        User replyToUser = userMap.get(reply.getReplyToUserId());
        vo.setReplyToUsername(replyToUser != null ? replyToUser.getUsername() : "");
        vo.setCreateTime(reply.getCreateTime());
        return vo;
    }

    /**
     * 空分页结果
     */
    private PageResult<CommentVO> emptyPage(Integer page, Integer size) {
        return new PageResult<>(0L, 0, page, size, new ArrayList<>());
    }

    /**
     * 删除某商品的所有评论列表缓存（按前缀）
     */
    private void evictCommentListCache(Long productId) {
        String pattern = "comment:list:" + productId + ":*";
        Set<String> keys = stringRedisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
            log.debug("已删除评论列表缓存: productId={}", productId);
        }
    }
}
