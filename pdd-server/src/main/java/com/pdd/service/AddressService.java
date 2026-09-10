package com.pdd.service;

import com.pdd.dto.UserAddressDTO;
import com.pdd.result.Result;
import com.pdd.vo.UserAddressVO;

import java.util.List;

public interface AddressService {
    /**
     * 新增用户地址
     */
    Result<Void> addAddress(UserAddressDTO userAddressDTO);
    /**
     * 修改用户地址
     */
    Result<Void> updateAddress(UserAddressDTO userAddressDTO);
    /**
     * 删除用户地址
     */
    Result<Void> deleteAddress(Integer id);
    /**
     * 查询用户地址列表
     */
    Result<List<UserAddressVO>> getAddressList();
}
