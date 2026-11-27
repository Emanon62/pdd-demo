package com.pdd.controller.admin;

import com.pdd.dto.CategoryDto;
import com.pdd.dto.CategoryStatusDTO;
import com.pdd.entity.Category;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/admin/category")
@Tag(name = "管理员对商品分类相关接口", description = "管理员对商品分类增删改查相关接口")
public class CategoryAdminController {

    @Autowired
    private CategoryService categoryService;

    /**
     * 后台分页查询分类列表（可按层级、状态筛选）
     */
    @GetMapping("/list")
    @Operation(summary = "后台分页查询分类列表（可按层级、状态筛选）")
    public Result<PageResult<Category>> list(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) Integer status) {
        log.info("后台分页查询分类列表：page={}, size={}, level={}, status={}", page, size, level, status);
        return categoryService.getCategoryPage(page, size, level, status);
    }
    /**
     * 新增商品分类
     */
    @PostMapping
    @Operation(summary = "新增商品分类")
    public Result addCategory(@RequestBody CategoryDto categoryDto) {
        log.info("新增商品分类：{}", categoryDto);
        return categoryService.addCategory(categoryDto);
    }
    /**
     * 更新商品分类
     */
    @PutMapping
    @Operation(summary = "更新商品分类")
    public Result updateCategory(@RequestBody CategoryDto categoryDto) {
        log.info("更新商品分类：{}", categoryDto);
        return categoryService.updateCategory(categoryDto);
    }
    /**
     * 删除商品分类
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除商品分类")
    public Result deleteCategory(@PathVariable Long id) {
        log.info("删除商品分类：{}", id);
        return categoryService.deleteCategory(id);
    }
    /**
     * 修改商品分类状态
     */
    @PutMapping("/status/{id}")
    @Operation(summary = "修改商品分类状态")
    public Result updateCategoryStatus(@PathVariable Long id, @RequestBody CategoryStatusDTO categoryStatusDTO) {
        log.info("修改商品分类状态：{}，状态：{}", id, categoryStatusDTO.getStatus());
        return categoryService.updateCategoryStatus(id, categoryStatusDTO.getStatus());
    }
}
