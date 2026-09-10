package com.pdd.controller.admin;

import com.pdd.dto.UserDTO;
import com.pdd.result.Result;
import com.pdd.service.UserService;
import com.pdd.vo.UserLoginVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/admin")
public class AdminController {
    @Autowired
    private UserService userService;
    /**
     * 登录功能
     * @param userDTO
     * 登录参数，手机号、密码
     */
    @PostMapping("/login")
    public Result<UserLoginVO> login(@RequestBody UserDTO userDTO) {
        log.info("管理员登录校验");
        return userService.login(userDTO);
    }
    /**
     * 登出功能
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        log.info("管理员登出");
        return userService.logout();
    }
}
