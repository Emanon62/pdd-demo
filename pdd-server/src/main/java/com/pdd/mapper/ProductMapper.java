package com.pdd.mapper;

import com.pdd.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper {

    /**
     * 分页查询上架商品列表（可按分类筛选、排序）
     */
    List<Product> selectPage(@Param("categoryId") Long categoryId,
                             @Param("sort") String sort,
                             @Param("order") String order,
                             @Param("offset") int offset,
                             @Param("limit") int limit);

    /**
     * 统计上架商品总数（可按分类筛选）
     */
    long countPage(@Param("categoryId") Long categoryId);

    /**
     * 全文搜索商品（分页）
     */
    List<Product> searchByKeyword(@Param("keyword") String keyword,
                                   @Param("offset") int offset,
                                   @Param("limit") int limit);

    /**
     * 统计搜索结果总数
     */
    long countSearch(@Param("keyword") String keyword);

    /**
     * 根据ID查询商品详情（关联分类名称）
     */
    Product selectById(@Param("id") Long id);

    /**
     * 下单后销量增加、库存减少（原子操作，库存不足时影响行数为0）
     * @param productId 商品ID
     * @param quantity  购买数量
     * @return 影响行数
     */
    int increaseSalesAndDecreaseStock(@Param("productId") Long productId,
                                      @Param("quantity") Integer quantity);

    /**
     * 取消订单后销量减少、库存增加（回补库存）
     * @param productId 商品ID
     * @param quantity  购买数量
     * @return 影响行数
     */
    int decreaseSalesAndIncreaseStock(@Param("productId") Long productId,
                                      @Param("quantity") Integer quantity);

    /**
     * 根据商品ID查询分类名称
     */
    String selectCategoryNameById(@Param("categoryId") Long categoryId);

    /**
     * 随机分页查询上架商品（首页使用）
     */
    List<Product> selectRandom(@Param("offset") int offset,
                               @Param("limit") int limit);

    /**
     * 统计全部上架商品总数
     */
    long countAll();

    /**
     * 判断指定分类下是否存在未软删除的商品（用于删除分类前校验）
     * 包含上架和下架商品，排除 deleted=0 的软删除记录
     */
    boolean existsByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 后台分页查询商品列表（可按分类、状态、名称关键词筛选，排除软删除商品）
     */
    List<Product> selectAdminPage(@Param("categoryId") Long categoryId,
                                  @Param("status") Integer status,
                                  @Param("keyword") String keyword,
                                  @Param("offset") int offset,
                                  @Param("limit") int limit);

    /**
     * 后台统计商品总数（可按分类、状态、名称关键词筛选，排除软删除商品）
     */
    long countAdminPage(@Param("categoryId") Long categoryId,
                        @Param("status") Integer status,
                        @Param("keyword") String keyword);
    /**
     * 新增商品
     */
    void insert(Product product);
    /**
     * 根据ID更新商品信息
     */
    void updateById(Product product);
    /**
     * 后台根据ID查询商品详情（不过滤状态，可回显下架商品，排除软删除）
     */
    Product selectAdminById(@Param("id") Long id);
}
