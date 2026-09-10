package com.pdd.service;

import com.pdd.dto.ProductDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.vo.ProductDetailVO;
import com.pdd.vo.ProductVO;

public interface ProductService {

    /**
     * 分页查询普通商品列表
     * @param categoryId 分类ID（可选）
     * @param page       页码（默认1）
     * @param size       每页条数（默认10）
     * @param sort       排序字段（price/sales/create_time，默认create_time）
     * @param order      排序方式（asc/desc，默认desc）
     */
    Result<PageResult<ProductVO>> getProductList(Long categoryId, Integer page, Integer size, String sort, String order);

    /**
     * 关键词模糊搜索商品
     * @param keyword 搜索关键词
     * @param page    页码（默认1）
     * @param size    每页条数（默认10）
     */
    Result<PageResult<ProductVO>> searchProducts(String keyword, Integer page, Integer size);

    /**
     * 查询商品详情
     * @param id 商品ID
     */
    Result<ProductDetailVO> getProductDetail(Long id);

    /**
     * 首页随机分页查询商品（不按分类筛选，随机排序）
     * @param page 页码（默认1）
     * @param size 每页条数（默认10）
     */
    Result<PageResult<ProductVO>> getHomeProducts(Integer page, Integer size);
    /**
     * 分页查询商品(管理端)
     * @param categoryId 分类ID（可选）
     * @param page       页码（默认1）
     * @param size       每页条数（默认10）
     * @param keyword    关键字（可选）
     * @param status     状态（可选）
     */
    Result<PageResult<ProductVO>> getProductPage(Long categoryId, Integer page, Integer size, String keyword, Integer status);
    /**
     * 新增商品
     * @param productDTO 商品信息
     */
    Result<ProductVO> addProduct(ProductDTO productDTO);
    /**
     * 删除商品
     * @param id 商品ID
     */
    Result deleteProduct(Long id);
    /**
     * 更新商品
     * @param productDTO 商品信息
     */
    Result updateProduct(ProductDTO productDTO);
    /**
     * 后台查询商品详情（含下架商品，用于编辑回显）
     * @param id 商品ID
     */
    Result<ProductDetailVO> getAdminProductDetail(Long id);
    /**
     * 商品上下架
     * @param id 商品ID
     * @param status 状态（0：下架，1：上架）
     */
    Result updateProductStatus(Long id, Integer status);
}
