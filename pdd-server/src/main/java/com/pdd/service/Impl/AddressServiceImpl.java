package com.pdd.service.Impl;

import com.pdd.context.BaseContext;
import com.pdd.dto.UserAddressDTO;
import com.pdd.entity.UserAddress;
import com.pdd.mapper.AddressMapper;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.AddressService;
import com.pdd.utils.RegexUtils;
import com.pdd.vo.UserAddressVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AddressServiceImpl implements AddressService {
    @Autowired
    private AddressMapper addressMapper;
    /**
     * 新增用户地址
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> addAddress(UserAddressDTO userAddressDTO) {
        //1.获取当前登录用户ID,判断当前用户地址是否超过四条
        Long userId = BaseContext.getCurrentId();
        int addressCount = addressMapper.getCountByUserId(userId);
        if (addressCount >= 4) {
            return Result.error(ResultCode.ADDRESS_COUNT_ERROR);
        }
        //2.验证手机号是否为空或格式错误
        if (RegexUtils.isPhoneInvalid(userAddressDTO.getReceiverPhone())) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号格式错误");
        }
        //3.更新旧地址的默认地址为否
        UserAddress userAddress = new UserAddress();
        userAddress.setUserId(userId);
        addressMapper.updateBatch(userAddress);
        //4.新增新地址,并设置为默认地址
        BeanUtils.copyProperties(userAddressDTO, userAddress);
        userAddress.setIsDefault("1");
        userAddress.setCreateTime(LocalDateTime.now());
        userAddress.setUpdateTime(LocalDateTime.now());
        addressMapper.insert(userAddress);
        //5.返回成功
        return Result.ok();
    }
    /**
     * 修改用户地址
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> updateAddress(UserAddressDTO userAddressDTO) {
        //1.根据ID查询用户地址
        UserAddress userAddress = addressMapper.selectById(userAddressDTO.getId());
        if (userAddress == null) {
            return Result.error(ResultCode.NOT_FOUND, "用户地址不存在");
        }
        //2.验证地址是否属于当前用户
        Long userId = BaseContext.getCurrentId();
        if (!userAddress.getUserId().equals(userId)) {
            return Result.error(ResultCode.FORBIDDEN, "无权修改他人地址");
        }
        //3.验证手机号格式
        if (RegexUtils.isPhoneInvalid(userAddressDTO.getReceiverPhone())) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号格式错误");
        }
        //4.处理默认地址逻辑
        String oldDefault = userAddress.getIsDefault();
        String newDefault = userAddressDTO.getIsDefault();
        //4.1 如果该地址要从默认改为非默认，则失败（至少保留一个默认地址）
        if ("1".equals(oldDefault) && "0".equals(newDefault)) {
            return Result.error(ResultCode.BAD_REQUEST, "至少需要保留一个默认地址");
        }
        //4.2 如果该地址要从非默认改为默认，则先将其他地址设为非默认
        if ("0".equals(oldDefault) && "1".equals(newDefault)) {
            UserAddress batchUpdate = new UserAddress();
            batchUpdate.setUserId(userId);
            addressMapper.updateBatch(batchUpdate);
        }
        //5.更新用户地址
        UserAddress userAddressUpdate = new UserAddress();
        BeanUtils.copyProperties(userAddressDTO, userAddressUpdate);
        userAddressUpdate.setUserId(userId);
        userAddressUpdate.setUpdateTime(LocalDateTime.now());
        addressMapper.updateById(userAddressUpdate);
        //6.返回成功
        return Result.ok();
    }
    /**
     * 删除用户地址
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> deleteAddress(Integer id) {
        //1.根据ID查询用户地址
        UserAddress userAddress = addressMapper.selectById(id.longValue());
        if (userAddress == null) {
            return Result.error(ResultCode.NOT_FOUND, "用户地址不存在");
        }
        //2.验证地址是否属于当前用户
        Long userId = BaseContext.getCurrentId();
        if (!userAddress.getUserId().equals(userId)) {
            return Result.error(ResultCode.FORBIDDEN, "无权删除他人地址");
        }
        //3.默认地址不允许删除
        if ("1".equals(userAddress.getIsDefault())) {
            return Result.error(ResultCode.BAD_REQUEST, "默认地址不允许删除");
        }
        //4.删除地址
        addressMapper.deleteById(id.longValue());
        //5.返回成功
        return Result.ok();
    }

    /**
     * 查询用户地址列表
     */
    @Override
    public Result<List<UserAddressVO>> getAddressList() {
        //1.获取当前登录用户ID
        Long userId = BaseContext.getCurrentId();
        //2.查询地址列表
        List<UserAddress> userAddressList = addressMapper.selectByUserId(userId);
        //3.转换为VO列表
        List<UserAddressVO> voList = userAddressList.stream().map(userAddress -> {
            UserAddressVO vo = new UserAddressVO();
            BeanUtils.copyProperties(userAddress, vo);
            return vo;
        }).collect(Collectors.toList());
        //4.返回结果
        return Result.ok(voList);
    }

}
