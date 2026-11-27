package com.pdd.controller.admin;

import com.pdd.dto.UserDTO;
import com.pdd.result.Result;
import com.pdd.service.UserService;
import com.pdd.vo.UserLoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/admin")
@Tag(name = "管理员相关接口", description = "管理员增删改查相关接口")
public class AdminController {
    @Autowired
    private UserService userService;
    /**
     * 登录功能
     * @param userDTO
     * 登录参数，手机号、密码
     */
    @PostMapping("/login")
    @Operation(summary = "管理员登录")
    public Result<UserLoginVO> login(@RequestBody UserDTO userDTO) {
        log.info("管理员登录校验");
        return userService.login(userDTO);
    }
    /**
     * 登出功能
     */
    @PostMapping("/logout")
    @Operation(summary = "管理员登出")
    public Result<Void> logout() {
        log.info("管理员登出");
        return userService.logout();
    }
}
