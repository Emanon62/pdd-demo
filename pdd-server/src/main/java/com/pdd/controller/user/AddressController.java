package com.pdd.controller.user;

import com.pdd.dto.UserAddressDTO;
import com.pdd.result.Result;
import com.pdd.service.AddressService;
import com.pdd.vo.UserAddressVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/user")
@Tag(name = "用户地址管理", description = "用户地址管理相关接口")
public class AddressController {
    @Autowired
    private AddressService addressService;
    /**
     * 新增用户地址
     */
    @PostMapping("/address")
    @Operation(summary = "新增用户地址", description = "新增用户地址")
    public Result<Void> addAddress(@RequestBody UserAddressDTO userAddressDTO) {
        log.info("新增用户地址：{}", userAddressDTO);
        return addressService.addAddress(userAddressDTO);
    }
    /**
     * 修改用户地址
     */
    @PutMapping("/address")
    @Operation(summary = "修改用户地址", description = "修改用户地址")
    public Result<Void> updateAddress(@RequestBody UserAddressDTO userAddressDTO) {
        log.info("修改用户地址：{}", userAddressDTO);
        return addressService.updateAddress(userAddressDTO);
    }
    /**
     * 删除用户地址
     */
    @DeleteMapping("/address/{id}")
    @Operation(summary = "删除用户地址", description = "删除用户地址")
    public Result<Void> deleteAddress(@PathVariable Integer id) {
        log.info("删除用户地址：{}", id);
        return addressService.deleteAddress(id);
    }
    /**
     * 查询用户地址列表
     */
    @Operation(summary = "查询用户地址列表", description = "查询用户地址列表")
    @GetMapping("/address/list")
    public Result<List<UserAddressVO>> getAddressList() {
        log.info("查询用户地址列表");
        return addressService.getAddressList();
    }
}
