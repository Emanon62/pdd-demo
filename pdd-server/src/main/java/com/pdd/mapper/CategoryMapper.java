package com.pdd.mapper;

import com.pdd.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CategoryMapper {

    /**
     * 查询所有启用状态的分类，按排序值升序排列
     * @return 分类列表
     */
    List<Category> selectAllEnabled();

    /**
     * 分页查询分类列表（可按层级、状态筛选）
     */
    List<Category> selectPage(@Param("level") Integer level,
                              @Param("status") Integer status,
                              @Param("offset") int offset,
                              @Param("limit") int limit);

    /**
     * 统计分类总数（可按层级、状态筛选）
     */
    long countPage(@Param("level") Integer level,
                   @Param("status") Integer status);
    /**
     * 插入新分类
     */
    void insert(Category category);
    /**
     * 根据ID更新分类信息
     */
    void updateById(Category category);
    /** 根据ID查询分类（用于校验） */
    Category selectById(@Param("id") Long id);
    /**
     * 根据父ID查询分类列表
     */
    List<Category> selectByParentId(@Param("parentId") Long parentId);

    /**
     * 根据ID删除分类
     * @param id
     */
    void deleteById(Long id);

}
