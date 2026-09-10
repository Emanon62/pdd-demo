package com.pdd.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class Category implements Serializable {

    private Long id;//分类id
    private String name;//分类名称
    private Long parentId;//父分类id
    private Integer level;  //分类等级
    private Integer sortOrder;//排序
    private String icon;//图标
    private Integer status;//状态
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
}
