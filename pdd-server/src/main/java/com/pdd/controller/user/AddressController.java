package com.pdd.controller.user;

import com.pdd.dto.UserAddressDTO;
import com.pdd.result.Result;
import com.pdd.service.AddressService;
import com.pdd.vo.UserAddressVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/user")
    public class AddressController {
    @Autowired
    private AddressService addressService;
    /**
     * 新增用户地址
     */
    @PostMapping("/address")
    public Result<Void> addAddress(@RequestBody UserAddressDTO userAddressDTO) {
        log.info("新增用户地址：{}", userAddressDTO);
        return addressService.addAddress(userAddressDTO);
    }
    /**
     * 修改用户地址
     */
    @PutMapping("/address")
    public Result<Void> updateAddress(@RequestBody UserAddressDTO userAddressDTO) {
        log.info("修改用户地址：{}", userAddressDTO);
        return addressService.updateAddress(userAddressDTO);
    }
    /**
     * 删除用户地址
     */
    @DeleteMapping("/address/{id}")
    public Result<Void> deleteAddress(@PathVariable Integer id) {
        log.info("删除用户地址：{}", id);
        return addressService.deleteAddress(id);
    }
    /**
     * 查询用户地址列表
     */
    @GetMapping("/address/list")
    public Result<List<UserAddressVO>> getAddressList() {
        log.info("查询用户地址列表");
        return addressService.getAddressList();
    }
}
