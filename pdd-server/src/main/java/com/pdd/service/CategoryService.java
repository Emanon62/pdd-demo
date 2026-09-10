package com.pdd.service;

import com.pdd.dto.CategoryDto;
import com.pdd.entity.Category;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.vo.CategoryVO;

import java.util.List;

public interface CategoryService {

    /**
     * 查询全部分类列表（树形结构：一级分类嵌套二级分类）
     * @return 分类树列表
     */
    Result<List<CategoryVO>> getCategoryList();

    /**
     * 后台分页查询分类列表（可按层级、状态筛选）
     */
    Result<PageResult<Category>> getCategoryPage(Integer page, Integer size, Integer level, Integer status);
    /**
     * 新增商品分类
     */
    Result addCategory(CategoryDto categoryDto);
    /**
     * 更新商品分类
     */
    Result updateCategory(CategoryDto categoryDto);
    /**
     * 删除商品分类
     */
    Result deleteCategory(Long id);
    /**
     * 修改商品分类状态
     */
    Result updateCategoryStatus(Long id, Integer status);
}
