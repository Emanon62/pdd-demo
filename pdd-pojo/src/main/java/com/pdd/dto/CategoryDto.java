package com.pdd.dto;

import lombok.Data;

@Data
public class CategoryDto {
    // 分类ID
    private Long id;

    // 分类名称
    private String name;

    // 父分类ID
    private Long parentId;//("默认0-一级分类")

    // 分类层级
    private Integer level;//默认1，二级分类传2

    //排序值
    private Integer sortOrder;

    //图标
    private String icon;
}
