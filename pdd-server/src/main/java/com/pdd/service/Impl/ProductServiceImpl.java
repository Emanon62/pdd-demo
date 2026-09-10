package com.pdd.service.Impl;

import cn.hutool.json.JSONUtil;
import com.pdd.constant.RedisConstants;
import com.pdd.dto.ProductDTO;
import com.pdd.entity.Product;
import com.pdd.mapper.CategoryMapper;
import com.pdd.mapper.ProductMapper;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.ProductService;
import com.pdd.vo.ProductDetailVO;
import com.pdd.vo.ProductVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProductServiceImpl implements ProductService {

    /**
     * 允许的排序字段白名单（防SQL注入）
     */
    private static final Set<String> ALLOWED_SORT = Set.of("price", "sales", "create_time");
    /**
     * 允许的排序方式白名单
     */
    private static final Set<String> ALLOWED_ORDER = Set.of("asc", "desc");

    /**
     * 商品详情富文本 HTML 白名单（防存储型 XSS）
     * relaxed() 放行常见排版标签；额外放行 style 以保留编辑器文字颜色/对齐/字号
     */
    private static final Safelist DETAIL_SAFELIST = Safelist.relaxed()
            .addAttributes(":all", "style")
            .addAttributes("img", "src", "alt", "width", "height")
            .addProtocols("img", "src", "https");

    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private CategoryMapper categoryMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RedissonClient redissonClient;

    /**
     * 空值占位符（防缓存穿透）
     */
    private static final String NULL_PLACEHOLDER = "NULL";

    /**
     * 击穿锁最大等待时间
     */
    private static final long LOCK_WAIT = 3L;
    /**
     * 击穿锁自动释放时间
     */
    private static final long LOCK_LEASE = 10L;

    /**
     * 分页查询普通商品列表
     */
    @Override
    public Result<PageResult<ProductVO>> getProductList(Long categoryId, Integer page, Integer size, String sort, String order) {
        // 1. 参数校验与默认值
        if (page == null || page < 1) page = 1;//默认第一页
        if (size == null || size < 1) size = 10;//默认每页10条
        if (sort == null || !ALLOWED_SORT.contains(sort)) sort = "create_time";//默认按创建时间排序
        if (order == null || !ALLOWED_ORDER.contains(order)) order = "desc";//默认降序

        // 2. 分页查询
        int offset = (page - 1) * size;//计算偏移量
        List<Product> products = productMapper.selectPage(categoryId, sort, order, offset, size);
        long total = productMapper.countPage(categoryId);

        // 3. 转换VO
        List<ProductVO> records = products.stream().map(p -> {
            ProductVO vo = new ProductVO();
            BeanUtils.copyProperties(p, vo);
            return vo;
        }).collect(Collectors.toList());

        // 4. 构建分页结果
        PageResult<ProductVO> pageResult = new PageResult<>();
        pageResult.setTotal(total);
        pageResult.setPages((int) Math.ceil((double) total / size));
        pageResult.setCurrent(page);
        pageResult.setSize(size);
        pageResult.setRecords(records);

        return Result.ok(pageResult);
    }

    /**
     * 关键词模糊搜索商品（MySQL FULLTEXT）
     */
    @Override
    public Result<PageResult<ProductVO>> searchProducts(String keyword, Integer page, Integer size) {
        // 1. 参数校验
        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.error(ResultCode.BAD_REQUEST, "搜索关键词不能为空");
        }
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;

        // 2. 分页搜索
        int offset = (page - 1) * size;
        List<Product> products = productMapper.searchByKeyword(keyword.trim(), offset, size);
        long total = productMapper.countSearch(keyword.trim());

        // 3. 转换VO
        List<ProductVO> records = products.stream().map(p -> {
            ProductVO vo = new ProductVO();
            BeanUtils.copyProperties(p, vo);
            return vo;
        }).collect(Collectors.toList());

        // 4. 构建分页结果
        PageResult<ProductVO> pageResult = new PageResult<>();
        pageResult.setTotal(total);
        pageResult.setPages((int) Math.ceil((double) total / size));
        pageResult.setCurrent(page);
        pageResult.setSize(size);
        pageResult.setRecords(records);

        return Result.ok(pageResult);
    }

    /**
     * 查询商品详情（防穿透 / 击穿 / 雪崩）
     */
    @Override
    public Result<ProductDetailVO> getProductDetail(Long id) {
        String cacheKey = String.format(RedisConstants.PRODUCT_DETAIL_KEY, id);

        // ========== 1. 查缓存 ==========
        String cachedJson = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cachedJson != null) {
            // 1a. 空值标记 → 穿透防护生效，直接返回不存在
            if (NULL_PLACEHOLDER.equals(cachedJson)) {
                log.debug("命中空值缓存: productId={}", id);
                return Result.error(ResultCode.NOT_FOUND, "商品不存在或已下架");
            }
            // 1b. 正常命中
            log.debug("商品详情命中缓存: productId={}", id);
            return Result.ok(JSONUtil.toBean(cachedJson, ProductDetailVO.class));
        }

        // ========== 2. 缓存未命中 → 加分布式锁防击穿 ==========
        String lockKey = String.format(RedisConstants.PRODUCT_LOCK_KEY, id);
        RLock lock = redissonClient.getLock(lockKey);

        try {
            if (lock.tryLock(LOCK_WAIT, LOCK_LEASE, TimeUnit.SECONDS)) {
                try {
                    // 2a. 双重检查：可能其他线程已经重建了缓存
                    cachedJson = stringRedisTemplate.opsForValue().get(cacheKey);
                    if (cachedJson != null) {
                        if (NULL_PLACEHOLDER.equals(cachedJson)) {
                            return Result.error(ResultCode.NOT_FOUND, "商品不存在或已下架");
                        }
                        // 2a. 正常命中
                        return Result.ok(JSONUtil.toBean(cachedJson, ProductDetailVO.class));
                    }

                    // 2b. 查库 + 构建 VO
                    ProductDetailVO vo = buildDetailFromDB(id);
                    if (vo == null) {
                        // 缓存空值，防穿透
                        stringRedisTemplate.opsForValue().set(
                                cacheKey, NULL_PLACEHOLDER,
                                RedisConstants.PRODUCT_NULL_TTL, TimeUnit.SECONDS);
                        log.debug("已缓存空值: productId={}", id);
                        return Result.error(ResultCode.NOT_FOUND, "商品不存在或已下架");
                    }

                    // 2c. 写缓存，TTL 加随机偏移防雪崩
                    long ttl = RedisConstants.PRODUCT_DETAIL_TTL
                            + ThreadLocalRandom.current().nextLong(RedisConstants.PRODUCT_DETAIL_TTL_JITTER);
                    stringRedisTemplate.opsForValue().set(
                            cacheKey, JSONUtil.toJsonStr(vo), ttl, TimeUnit.SECONDS);
                    log.debug("商品详情已写入缓存: productId={}, ttl={}s", id, ttl);

                    return Result.ok(vo);
                } finally {
                    lock.unlock();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("获取分布式锁被中断: productId={}", id);
        }

        // ========== 3. 锁获取失败 → 降级直查 DB ==========
        log.warn("获取分布式锁超时，降级直查DB: productId={}", id);
        ProductDetailVO vo = buildDetailFromDB(id);
        if (vo == null) {
            return Result.error(ResultCode.NOT_FOUND, "商品不存在或已下架");
        }
        return Result.ok(vo);
    }

    /**
     * 从 DB 构建商品详情 VO（返回 null 表示商品不存在）
     */
    private ProductDetailVO buildDetailFromDB(Long id) {
        return buildDetail(productMapper.selectById(id));
    }

    /**
     * 后台查询商品详情（含下架商品，用于编辑回显）
     */
    @Override
    public Result<ProductDetailVO> getAdminProductDetail(Long id) {
        ProductDetailVO vo = buildDetail(productMapper.selectAdminById(id));
        if (vo == null) {
            return Result.error(ResultCode.NOT_FOUND, "商品不存在");
        }
        return Result.ok(vo);
    }

    /**
     * 将 Product 实体转换为详情 VO（返回 null 表示商品不存在）
     */
    private ProductDetailVO buildDetail(Product product) {
        if (product == null) {
            return null;
        }
        // 查询分类名称
        String categoryName = productMapper.selectCategoryNameById(product.getCategoryId());
        // 解析图片 JSON 字符串
        List<String> imageList = Collections.emptyList();
        if (product.getImages() != null && !product.getImages().isEmpty()) {
            try {
                imageList = JSONUtil.toList(product.getImages(), String.class);
            } catch (Exception e) {
                imageList = Collections.emptyList();
            }
        }

        return ProductDetailVO.builder()
                .id(product.getId())
                .name(product.getName())
                .categoryId(product.getCategoryId())
                .categoryName(categoryName != null ? categoryName : "")
                .price(product.getPrice())
                .stock(product.getStock())
                .description(product.getDescription())
                .detail(product.getDetail())
                .mainImage(product.getMainImage())
                .images(imageList)
                .sales(product.getSales())
                .status(product.getStatus())
                .createTime(product.getCreateTime())
                .updateTime(product.getUpdateTime())
                .build();
    }

    /**
     * 首页随机分页查询商品
     */
    @Override
    public Result<PageResult<ProductVO>> getHomeProducts(Integer page, Integer size) {
        // 1. 参数校验与默认值
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;

        // 2. 随机分页查询
        int offset = (page - 1) * size;
        List<Product> products = productMapper.selectRandom(offset, size);
        long total = productMapper.countAll();

        // 3. 转换VO
        List<ProductVO> records = products.stream().map(p -> {
            ProductVO vo = new ProductVO();
            BeanUtils.copyProperties(p, vo);
            return vo;
        }).collect(Collectors.toList());

        // 4. 构建分页结果
        PageResult<ProductVO> pageResult = new PageResult<>();
        pageResult.setTotal(total);
        pageResult.setPages((int) Math.ceil((double) total / size));
        pageResult.setCurrent(page);
        pageResult.setSize(size);
        pageResult.setRecords(records);

        return Result.ok(pageResult);
    }

    /**
     * 分页查询商品(管理端)
     *
     * @param categoryId 分类 ID
     * @param page       页码
     * @param size       每页大小
     * @param keyword    关键词
     * @param status     状态
     * @return 商品分页列表
     */
    @Override
    public Result<PageResult<ProductVO>> getProductPage(Long categoryId, Integer page, Integer size, String keyword, Integer status) {
        // 1. 参数校验与默认值
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;
        size = Math.min(size, 100);// 最多返回 100 条记录

        // 2. 关键字去除首尾空格，空串视为未传
        String trimmedKeyword = (keyword == null || keyword.trim().isEmpty()) ? null : keyword.trim();

        // 3. 分页查询
        int offset = (page - 1) * size;
        List<Product> products = productMapper.selectAdminPage(categoryId, status, trimmedKeyword, offset, size);
        long total = productMapper.countAdminPage(categoryId, status, trimmedKeyword);

        // 4. 转换VO
        List<ProductVO> records = products.stream().map(p -> {
            ProductVO vo = new ProductVO();
            BeanUtils.copyProperties(p, vo);
            return vo;
        }).collect(Collectors.toList());

        // 5. 构建分页结果
        PageResult<ProductVO> pageResult = new PageResult<>();
        pageResult.setTotal(total);
        pageResult.setPages((int) Math.ceil((double) total / size));
        pageResult.setCurrent(page);
        pageResult.setSize(size);
        pageResult.setRecords(records);

        return Result.ok(pageResult);
    }

    /**
     * 添加商品
     */
    @Override
    public Result<ProductVO> addProduct(ProductDTO productDTO) {
        //1.校验所属分类是否存在
        if (categoryMapper.selectById(productDTO.getCategoryId()) == null) {
            return Result.error(ResultCode.BAD_REQUEST, "所属分类不存在");
        }
        Product product = new Product();
        BeanUtils.copyProperties(productDTO, product);
        // 轮播图：DTO 为 String[]，实体/DB 为 JSON 字符串，copyProperties 无法把数组拷到字符串字段，需手动序列化
        if (productDTO.getImages() != null) {
            product.setImages(JSONUtil.toJsonStr(productDTO.getImages()));
        }
        // 商品详情富文本：白名单净化，防存储型 XSS
        product.setDetail(sanitizeDetail(product.getDetail()));
        product.setStatus(0);
        product.setSales(0);
        product.setCreateTime(LocalDateTime.now());
        product.setUpdateTime(LocalDateTime.now());
        product.setDeleted(0);
        productMapper.insert(product);
        // 返回完整 VO（含自增 id、分类名、创建时间），前端可本地插入，避免新增后重拉列表
        return Result.ok(buildProductVO(product));
    }

    /**
     * 将 Product 实体转换为列表 VO（补充分类名称）
     */
    private ProductVO buildProductVO(Product product) {
        ProductVO vo = new ProductVO();
        BeanUtils.copyProperties(product, vo);
        String categoryName = productMapper.selectCategoryNameById(product.getCategoryId());
        vo.setCategoryName(categoryName != null ? categoryName : "");
        return vo;
    }

    /**
     * 删除商品
     */
    @Override
    public Result deleteProduct(Long id) {
        //1.校验商品是否存在（含下架商品）
        if (productMapper.selectAdminById(id) == null) {
            return Result.error(ResultCode.NOT_FOUND, "商品不存在");
        }
        //2.逻辑删除
        Product product = new Product();
        product.setId(id);
        product.setDeleted(1);
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
        //3.返回成功
        return Result.ok();
    }

    /**
     * 更新商品
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result updateProduct(ProductDTO productDTO) {
        //1.校验商品是否存在（含下架商品）
        if (productDTO.getId() == null || productMapper.selectAdminById(productDTO.getId()) == null) {
            return Result.error(ResultCode.NOT_FOUND, "商品不存在");
        }
        //2.校验所属分类是否存在
        if (categoryMapper.selectById(productDTO.getCategoryId()) == null) {
            return Result.error(ResultCode.BAD_REQUEST, "所属分类不存在");
        }
        Product product = new Product();
        BeanUtils.copyProperties(productDTO, product);
        // 轮播图：DTO 为 String[]，实体/DB 为 JSON 字符串，copyProperties 无法把数组拷到字符串字段，需手动序列化
        if (productDTO.getImages() != null) {
            product.setImages(JSONUtil.toJsonStr(productDTO.getImages()));
        }
        // 商品详情富文本：白名单净化，防存储型 XSS
        product.setDetail(sanitizeDetail(product.getDetail()));
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
        //清理缓存
        String cacheKey = String.format(RedisConstants.PRODUCT_DETAIL_KEY, productDTO.getId());
        stringRedisTemplate.delete(cacheKey);
        return Result.ok();
    }
    /**
     * 更新商品状态
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result updateProductStatus(Long id, Integer status) {
        //1.校验商品是否存在（含下架商品）
        if (productMapper.selectAdminById(id) == null) {
            return Result.error(ResultCode.NOT_FOUND, "商品不存在");
        }
        //2.更新状态
        Product product = new Product();
        product.setId(id);
        product.setStatus(status);
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
        //3.返回成功
        return Result.ok();
    }

    /**
     * 净化商品详情富文本，去掉白名单之外的标签/属性/协议
     */
    private String sanitizeDetail(String html) {
        if (html == null || html.isEmpty()) {
            return html;
        }
        return Jsoup.clean(html, DETAIL_SAFELIST);
    }

}