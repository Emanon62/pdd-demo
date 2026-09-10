package com.pdd.service.Impl;

import cn.hutool.json.JSONUtil;
import com.pdd.constant.RedisConstants;
import com.pdd.dto.CategoryDto;
import com.pdd.entity.Category;
import com.pdd.mapper.CategoryMapper;
import com.pdd.mapper.ProductMapper;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.CategoryService;
import com.pdd.vo.CategoryVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CategoryServiceImpl implements CategoryService {

    @Autowired
    private CategoryMapper categoryMapper;
    @Autowired
    private ProductMapper productMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private RedissonClient redissonClient;
    @Resource
    private PlatformTransactionManager transactionManager;

    /**
     * 查询全部分类列表（树形结构，带Redis缓存）
     * 一级分类嵌套二级分类，仅返回启用状态的分类
     */
    @Override
    public Result<List<CategoryVO>> getCategoryList() {
        // 1. 先查 Redis 缓存
        String cachedJson = stringRedisTemplate.opsForValue().get(RedisConstants.CATEGORY_LIST_KEY);
        if (cachedJson != null) {
            List<CategoryVO> cachedList = JSONUtil.toList(cachedJson, CategoryVO.class);
            log.debug("分类列表命中缓存，共 {} 个一级分类", cachedList.size());
            return Result.ok(cachedList);
        }

        // 2. 缓存未命中，查询数据库（已按 level, sort_order 排序）
        List<Category> allCategories = categoryMapper.selectAllEnabled();

        // 3. 筛选一级分类（parentId=0）并转换为 VO
        List<CategoryVO> tree = allCategories.stream()
                .filter(c -> c.getParentId() == 0)
                .map(c -> {
                    CategoryVO vo = new CategoryVO();
                    BeanUtils.copyProperties(c, vo);
                    // 4. 填充二级分类
                    List<CategoryVO> children = allCategories.stream()
                            .filter(child -> child.getParentId().equals(c.getId()))
                            .map(child -> {
                                CategoryVO childVO = new CategoryVO();
                                BeanUtils.copyProperties(child, childVO);
                                return childVO;
                            })
                            .collect(Collectors.toList());
                    vo.setChildren(children.isEmpty() ? Collections.emptyList() : children);
                    return vo;
                })
                .collect(Collectors.toList());

        // 5. 写入 Redis 缓存
        stringRedisTemplate.opsForValue().set(
                RedisConstants.CATEGORY_LIST_KEY,
                JSONUtil.toJsonStr(tree),
                RedisConstants.CATEGORY_LIST_TTL,
                TimeUnit.SECONDS
        );
        log.debug("分类列表已写入缓存，共 {} 个一级分类", tree.size());

        return Result.ok(tree);
    }

    /**
     * 后台分页查询分类列表（可按层级、状态筛选）
     */
    @Override
    public Result<PageResult<Category>> getCategoryPage(Integer page, Integer size, Integer level, Integer status) {
        // 1. 参数校验与默认值
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;
        size = Math.min(size, 100); // 最多返回 100 条记录

        // 2. 分页查询
        int offset = (page - 1) * size;
        List<Category> list = categoryMapper.selectPage(level, status, offset, size);
        long total = categoryMapper.countPage(level, status);

        // 3. 构建分页结果
        PageResult<Category> pageResult = new PageResult<>();
        pageResult.setTotal(total);
        pageResult.setPages((int) ((total + size - 1) / size));
        pageResult.setCurrent(page);
        pageResult.setSize(size);
        pageResult.setRecords(list);

        return Result.ok(pageResult);
    }

    /**
     * 新增商品分类
     */
    @Override
    public Result addCategory(CategoryDto categoryDto) {
        // 1. 校验父分类：parentId 非 0 时父分类必须存在
        Long parentId = categoryDto.getParentId() == null ? 0L : categoryDto.getParentId();
        if (parentId != 0 && categoryMapper.selectById(parentId) == null) {
            return Result.error(ResultCode.BAD_REQUEST, "父分类不存在");
        }

        // 2. 转换为实体类并设置默认值
        Category category = new Category();
        BeanUtils.copyProperties(categoryDto, category);
        category.setParentId(parentId);
        category.setStatus(1);
        LocalDateTime now = LocalDateTime.now();
        category.setCreateTime(now);
        category.setUpdateTime(now);

        // 3. 保存到数据库
        categoryMapper.insert(category);

        // 4. 清除缓存
        evictCategoryCache();
        return Result.ok(category);
    }

    /**
     * 更新商品分类（动态更新 + 业务校验 + 清缓存）
     */
    @Override
    public Result updateCategory(CategoryDto categoryDto) {
        // 1. id 必填
        if (categoryDto.getId() == null) {
            return Result.error(ResultCode.BAD_REQUEST, "分类ID不能为空");
        }

        // 2. 查询原始分类，校验是否存在
        Category existing = categoryMapper.selectById(categoryDto.getId());
        if (existing == null) {
            return Result.error(ResultCode.NOT_FOUND, "分类不存在");
        }

        // 3. 业务校验：如果改了 parentId，需要校验父分类合法性
        if (categoryDto.getParentId() != null) {
            // 不能把自己设为自己的父分类
            if (categoryDto.getParentId().equals(categoryDto.getId())) {
                return Result.error(ResultCode.BAD_REQUEST, "不能将自己设为父分类");
            }
            // 如果 parentId 不为 0，校验父分类必须存在
            if (categoryDto.getParentId() != 0) {
                Category parent = categoryMapper.selectById(categoryDto.getParentId());
                if (parent == null) {
                    return Result.error(ResultCode.BAD_REQUEST, "父分类不存在");
                }
            }
        }

        // 4. DTO 转实体 + 手动设置 updateTime
        Category category = new Category();
        BeanUtils.copyProperties(categoryDto, category);
        category.setUpdateTime(LocalDateTime.now());

        // 5. 执行更新
        categoryMapper.updateById(category);

        // 6. 清除用户端分类缓存
        evictCategoryCache();

        return Result.ok();
    }

    /**
     * 删除商品分类
     */
    @Override
    public Result deleteCategory(Long id) {
        RLock lock = redissonClient.getLock("lock:category:del:" + id);
        boolean locked = false;
        try {
            // 尝试加锁：等待5s，锁超时30s
            locked = lock.tryLock(5, 30, TimeUnit.SECONDS);
            if (!locked) {
                return Result.error(ResultCode.BUSY, "操作繁忙，请稍后重试");
            }

            // 1. 校验分类是否存在
            Category category = categoryMapper.selectById(id);
            if (category == null) {
                return Result.error(ResultCode.NOT_FOUND, "分类不存在");
            }
            // 2. 校验分类是否可删除（无子分类、无商品）
            Result validate = validateLeafCategory(id);
            if (validate != null) {
                return validate;
            }

            // 3. 锁内、事务内执行删除，提交后再清缓存，最后释放锁（避免并发读到旧数据）
            new TransactionTemplate(transactionManager).execute(status -> {
                categoryMapper.deleteById(id);
                return null;
            });
            evictCategoryCache();

            return Result.ok();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("删除分类被中断,id:{}", id, e);
            return Result.error(ResultCode.INTERNAL_ERROR, "删除失败");
        } finally {
            // 判断当前线程持有锁才释放，防止误解锁
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 修改商品分类状态
     * @param id
     * @param status
     * @return
     */
    @Override
    public Result updateCategoryStatus(Long id, Integer status) {
        // 1. 参数校验：status 必填
        if (status == null) {
            return Result.error(ResultCode.BAD_REQUEST, "状态不能为空");
        }
        // 2. 校验分类是否存在
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            return Result.error(ResultCode.NOT_FOUND, "分类不存在");
        }
        // 3. 校验分类是否可操作（无子分类、无商品）
        Result validate = validateLeafCategory(id);
        if (validate != null) {
            return validate;
        }
        // 4. 修改分类状态
        category.setStatus(status);
        categoryMapper.updateById(category);
        // 5. 清除缓存
        evictCategoryCache();
        return Result.ok();
    }

    /**
     * 校验分类是否无子分类且无商品（删除/停用前校验）
     * @return 校验失败时返回错误 Result，通过时返回 null
     */
    private Result validateLeafCategory(Long id) {
        if (!categoryMapper.selectByParentId(id).isEmpty()) {
            return Result.error(ResultCode.BAD_REQUEST, "分类下有子分类，请先删除子分类");
        }
        if (productMapper.existsByCategoryId(id)) {
            return Result.error(ResultCode.EXISTS_PRODUCT);
        }
        return null;
    }

    /**
     * 清除用户端分类列表缓存
     */
    private void evictCategoryCache() {
        stringRedisTemplate.delete(RedisConstants.CATEGORY_LIST_KEY);
    }
}
