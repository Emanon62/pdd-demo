package com.pdd.controller.user;

import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.service.CategoryService;
import com.pdd.service.ProductService;
import com.pdd.vo.CategoryVO;
import com.pdd.vo.ProductDetailVO;
import com.pdd.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/user")
@Tag(name = "用户商品管理", description = "用户商品管理相关接口")
public class ShopUserController {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductService productService;

    /**
     * 查询全部分类列表（树形结构）
     * 无需登录
     */
    @GetMapping("/category/list")
    @Operation(summary = "查询全部分类列表")
    public Result<List<CategoryVO>> getCategoryList() {
        log.info("查询全部分类列表");
        return categoryService.getCategoryList();
    }

    /**
     * 分页查询普通商品列表
     * 无需登录
     */
    @GetMapping("/shop/list")
    @Operation(summary = "分页查询普通商品列表")
    public Result<PageResult<ProductVO>> getProductList(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false, defaultValue = "create_time") String sort,
            @RequestParam(required = false, defaultValue = "desc") String order) {
        log.info("分页查询商品列表：categoryId={}, page={}, size={}, sort={}, order={}", categoryId, page, size, sort, order);
        return productService.getProductList(categoryId, page, size, sort, order);
    }

    /**
     * 商品关键词模糊搜索
     * 无需登录
     */
    @GetMapping("/shop/search")
    @Operation(summary = "商品关键词模糊搜索")
    public Result<PageResult<ProductVO>> searchProducts(
            @RequestParam String keyword,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        log.info("搜索商品：keyword={}, page={}, size={}", keyword, page, size);
        return productService.searchProducts(keyword, page, size);
    }

    /**
     * 首页随机分页查询商品（不按分类筛选）
     * 无需登录
     */
    @GetMapping("/shop/home")
    @Operation(summary = "首页随机分页查询商品（不按分类筛选）")
    public Result<PageResult<ProductVO>> getHomeProducts(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        log.info("首页随机查询商品：page={}, size={}", page, size);
        return productService.getHomeProducts(page, size);
    }

    /**
     * 查询商品详情
     * 无需登录
     */
    @GetMapping("/shop/{id}")
    @Operation(summary = "查询商品详情")
    public Result<ProductDetailVO> getProductDetail(@PathVariable Long id) {
        log.info("查询商品详情：id={}", id);
        return productService.getProductDetail(id);
    }
}
