package com.pdd.controller.user;

import com.pdd.dto.*;
import com.pdd.result.Result;
import com.pdd.service.UserService;
import com.pdd.vo.UserLoginVO;
import com.pdd.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/user")
@Tag(name = "用户模块", description = "用户相关接口")
public class UserController {
    @Autowired
    private UserService userService;

    /**
     * 发送手机验证码
     */
    @PostMapping("/code")
    @Operation(summary = "发送手机验证码")
    public Result<Void> sendCode(@RequestBody SendCodeDTO dto) {
        log.info("发送验证码，手机号：{}，类型：{}", dto.getPhone(), dto.getType());
        return userService.sendCode(dto.getPhone(), dto.getType());
    }
    /**
     * 登录功能
     * @param userDTO
     * 登录参数，手机号、密码
     */
    @PostMapping("/login")
    @Operation(summary = "用户登录")
    public Result<UserLoginVO> login(@RequestBody UserDTO userDTO) {
        log.info("用户登录，手机号：{}", userDTO.getPhone());
        return userService.login(userDTO);
    }
    /**
     * 注册功能
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册")
    public Result<UserLoginVO> register(@RequestBody UserDTO userDTO) {
        log.info("用户注册，手机号：{}", userDTO.getPhone());
        return userService.register(userDTO);
    }
    /**
     * 登出功能
     */
    @PostMapping("/logout")
    @Operation(summary = "用户登出")
    public Result<Void> logout() {
        log.info("用户登出");
        return userService.logout();
    }
    /**
     * 查看个人资料
     */
    @GetMapping("/info")
    @Operation(summary = "查看个人资料")
    public Result<UserVO> getUserInfo() {
        log.info("查看个人资料");
        return userService.getUserInfo();
    }
    /**
     * 修改个人资料
     */
    @PutMapping("/update")
    @Operation(summary = "修改个人资料")
    public Result<Void> updateUserInfo(@RequestBody UserDTO userDTO) {
        log.info("修改个人资料" );
        return userService.updateUserInfo(userDTO);
    }
    /**
     * 修改密码
     */
    @PutMapping("/password")
    @Operation(summary = "修改密码")
    public Result<Void> updatePassword(@RequestBody PasswordDTO passwordDTO) {
        log.info("修改密码" );
        return userService.updatePassword(passwordDTO);
    }
    /**
     * 短信找回密码
     */
    @PutMapping("/password/reset")
    @Operation(summary = "短信找回密码")
    public Result<Void> resetPassword(@RequestBody PasswordResetDTO passwordResetDTO) {
        log.info("短信找回密码" );
        return userService.resetPassword(passwordResetDTO);
    }
    /**
     * 修改绑定手机号
     */
   @PutMapping("/phone")
   @Operation(summary = "修改绑定手机号")
    public Result<Void> updatePhone(@RequestBody PhoneChangeDTO phoneChangeDTO) {
        log.info("修改绑定手机号" );
        return userService.updatePhone(phoneChangeDTO);
    }

}
