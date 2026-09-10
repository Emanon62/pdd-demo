package com.pdd.mapper;

import com.pdd.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {

    /**
     * 根据手机号查询用户
     */
    User queryByPhone(String phone);

    /**
     * 根据主键更新用户（动态更新非空字段）
     */
    int updateById(User user);
    /**
     * 插入用户
     */
    void insert(User user);
    /**
     * 根据主键查询用户
     */
    User queryById(Long userId);

    /**
     * 根据ID列表批量查询用户（用于评论列表取 username/avatar）
     */
    List<User> selectByIds(@Param("ids") List<Long> ids);
    /**
     * 根据条件分页查询用户
     */
    List<User> selectListByPage(int offset, Integer size, String phone, Integer status);
    /**
     * 根据手机号和状态统计用户数量
     */
    long countByPhoneAndStatus(String phone, Integer status);
}
