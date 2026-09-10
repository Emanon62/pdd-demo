package com.pdd.mapper;

import com.pdd.entity.UserAddress;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface AddressMapper {
    /**
     * 根据用户ID查询用户地址数量
     * @param userId 用户ID
     * @return 用户地址数量
     */
    int getCountByUserId(Long userId);
    /**
     * 新增用户地址
     * @param userAddress 用户地址
     */
    void insert(UserAddress userAddress);
    /**
     * 批量更新用户地址
     * @param userAddress 用户地址数组
     */
    void updateBatch(UserAddress userAddress);
    /**
     * 根据ID查询用户地址
     * @param id 地址ID
     * @return 用户地址
     */
    UserAddress selectById(Long id);
    /**
     * 更新用户地址
     * @param userAddress 用户地址
     */
    void updateById(UserAddress userAddress);
    /**
     * 根据ID删除用户地址
     * @param id 地址ID
     */
    void deleteById(Long id);
    /**
     * 根据用户ID查询地址列表
     * @param userId 用户ID
     * @return 用户地址列表
     */
    List<UserAddress> selectByUserId(Long userId);
}

