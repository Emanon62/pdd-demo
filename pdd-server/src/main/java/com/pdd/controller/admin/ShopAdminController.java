package com.pdd.controller.admin;

import com.pdd.dto.CategoryStatusDTO;
import com.pdd.dto.ProductDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.service.ProductService;
import com.pdd.vo.ProductDetailVO;
import com.pdd.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/shop")
@Slf4j
@Tag(name = "管理员对商品相关接口", description = "管理员对商品增删改查相关接口")
public class ShopAdminController {
    @Autowired
    private ProductService productService;
    /**
     * 获取商品列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取商品列表", description = "获取商品列表")
    public Result<PageResult<ProductVO>> getProductList(
            @RequestParam(required = false, defaultValue = "1") Integer page,// 页码
            @RequestParam(required = false, defaultValue = "10") Integer size,// 每页大小
            @RequestParam(required = false) Long categoryId,// 分类ID
            @RequestParam(required = false) String keyword,// 关键字
            @RequestParam(required = false) Integer status) {// 状态
        log.info("获取商品列表：page={}, size={}, categoryId={}, keyword={}, status={}", page, size, categoryId, keyword, status);
        return productService.getProductPage(categoryId, page, size, keyword, status);
    }
    /**
     * 新增商品
     */
    @PostMapping
    @Operation(summary = "新增商品", description = "新增商品")
    public Result<ProductVO> addProduct(@RequestBody ProductDTO productDTO) {
        log.info("新增商品：{}", productDTO);
        return productService.addProduct(productDTO);
    }
    /**
     * 删除商品
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除商品", description = "删除商品")
    public Result deleteProduct(@PathVariable Long id) {
        log.info("删除商品：{}", id);
        return productService.deleteProduct(id);
    }
    /**
     * 根据ID获取商品详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取商品详情", description = "根据ID获取商品详情")
    public Result<ProductDetailVO> getProductDetail(@PathVariable Long id) {
        log.info("根据ID {}获取商品详情", id);
        return productService.getAdminProductDetail(id);
    }

    /**
     * 更新商品
     */
    @PutMapping
    @Operation(summary = "更新商品", description = "更新商品")
    public Result updateProduct(@RequestBody ProductDTO productDTO) {
        log.info("更新商品：{}", productDTO);
        return productService.updateProduct(productDTO);
    }
    /**
     * 商品上下架
     */
    @PutMapping("/status/{id}")
    @Operation(summary = "商品上下架", description = "商品上下架")
    public Result updateProductStatus(@PathVariable Long id, @RequestBody CategoryStatusDTO categoryStatusDTO) {
        log.info("商品上下架：id={}, status={}", id, categoryStatusDTO.getStatus());
        return productService.updateProductStatus(id, categoryStatusDTO.getStatus());
    }
}
