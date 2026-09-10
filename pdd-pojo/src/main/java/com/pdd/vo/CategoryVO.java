package com.pdd.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryVO {

    private Long id;//分类id
    private String name;//分类名称
    private Long parentId;//父分类id
    private Integer level;//分类等级
    private Integer sortOrder;//排序
    private String icon;//图标
    private Integer status;//状态
    private List<CategoryVO> children;//子分类
}
