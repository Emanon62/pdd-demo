package com.pdd.controller.admin;

import com.pdd.dto.UserStatusDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.service.UserService;
import com.pdd.vo.ProductVO;
import com.pdd.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/user")
@Slf4j
public class UserAdminController {
    @Autowired
    private UserService userService;
    /**
     * 分页查询所有用户
     */
    @GetMapping("/list")
    public Result<PageResult<UserVO>> getUserList(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) Integer status
    ){
        log.info("分页查询所有用户：page={}, size={}, phone={}, status={}", page, size, phone, status);
        return userService.getUserList(page, size, phone, status);
    }
    /**
     * 禁用用户(封号)
     */
    @PutMapping("/status/{id}")
    public Result updateStatus(@PathVariable Long id, @RequestBody UserStatusDTO userStatusDTO){
        log.info("禁用用户：id={}, status={}", id, userStatusDTO.getStatus());
        return userService.updateStatus(id, userStatusDTO.getStatus());
    }
}
