package com.pdd.service;

import com.pdd.dto.PasswordDTO;
import com.pdd.dto.PasswordResetDTO;
import com.pdd.dto.PhoneChangeDTO;
import com.pdd.dto.UserDTO;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.vo.UserLoginVO;
import com.pdd.vo.UserVO;

public interface UserService {

    /**
     * 发送手机验证码
     * @param phone 手机号
     * @param type  验证码类型：1-注册, 2-找回密码, 3-修改绑定手机号
     */
    Result<Void> sendCode(String phone, Integer type);
    /**
     * 登录功能
     * @param userDTO
     * 登录参数，手机号、密码
     */
    Result<UserLoginVO> login(UserDTO userDTO);
    /**
     * 注册功能
     */
    Result<UserLoginVO> register(UserDTO userDTO);
    /**
     * 登出功能
     */
    Result<Void> logout();
    /**
     * 查看个人资料
     */
    Result<UserVO> getUserInfo();
    /**
     * 修改个人资料
     * 用户名、性别、头像
     */
    Result<Void> updateUserInfo(UserDTO userDTO);
    /**
     * 修改密码
     */
    Result<Void> updatePassword(PasswordDTO passwordDTO);
    /**
     * 短信找回密码
     */
    Result<Void> resetPassword(PasswordResetDTO passwordResetDTO);
    /**
     * 修改绑定手机号
     */
    Result<Void> updatePhone(PhoneChangeDTO phoneChangeDTO);
    /**
     * 分页查询所有用户
     */
    Result<PageResult<UserVO>> getUserList(Integer page, Integer size, String phone, Integer status);
    /**
     * 禁用用户(封号)
     */
    Result updateStatus(Long id, Integer status);
}
