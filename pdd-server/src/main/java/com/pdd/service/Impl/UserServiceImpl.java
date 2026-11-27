package com.pdd.service.Impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.fasterxml.jackson.databind.ser.Serializers;
import com.pdd.constant.RedisConstants;
import com.pdd.context.BaseContext;
import com.pdd.dto.PasswordDTO;
import com.pdd.dto.PasswordResetDTO;
import com.pdd.dto.PhoneChangeDTO;
import com.pdd.dto.UserDTO;
import com.pdd.entity.User;
import com.pdd.mapper.UserMapper;
import com.pdd.result.PageResult;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.service.UserService;
import com.pdd.utils.RegexUtils;
import com.pdd.vo.ProductVO;
import com.pdd.vo.UserLoginVO;
import com.pdd.vo.UserVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserMapper userMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 发送手机验证码
     */
    @Override
    public Result<Void> sendCode(String phone, Integer type) {
        // 1.校验手机号格式
        if (RegexUtils.isPhoneInvalid(phone)) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号格式错误");
        }
        // 2.校验验证码类型
        if (type == null || (type < 1 || type > 3)) {
            return Result.error(ResultCode.BAD_REQUEST, "验证码类型错误");
        }
        // 3.校验60秒内是否已发送
        String limitKey = String.format(RedisConstants.LOGIN_CODE_LIMIT_KEY, type, phone);
        if (stringRedisTemplate.hasKey(limitKey)) {
            return Result.error(ResultCode.TOO_MANY_REQUESTS, "发送过于频繁，请60秒后再试");
        }
        // 4.生成验证码
        String code = RandomUtil.randomNumbers(6);
        // 5.保存验证码到Redis（TTL 300秒），同时设置60秒发送间隔标记
        String codeKey = String.format(RedisConstants.LOGIN_CODE_KEY, type, phone);
        stringRedisTemplate.opsForValue().set(codeKey, code, RedisConstants.LOGIN_CODE_TTL, TimeUnit.SECONDS);
        stringRedisTemplate.opsForValue().set(limitKey, "1", RedisConstants.LOGIN_CODE_RESEND_LIMIT, TimeUnit.SECONDS);
        // 6.返回
        log.info("发送验证码成功，type={}, code={}, phone={}", type, code, phone);
        return Result.okWithMessage("验证码已发送");
    }
    /**
     * 登录功能
     * @param userDTO
     * 登录参数，手机号、密码
     */
    @Override
    public Result<UserLoginVO> login(UserDTO userDTO) {
        String phone = userDTO.getPhone();
        String password = userDTO.getPassword();
        //1.校验手机号和密码
        User user = userMapper.queryByPhone(phone);
        if (user == null) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号或密码错误");
        }
        if (user.getStatus() == 0) {
            return Result.error(ResultCode.FORBIDDEN, "账号已被禁用");
        }
        if (!BCrypt.checkpw(password, user.getPassword())) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号或密码错误");
        }

        //校验成功,随机生成token,并保存到Redis
        String token = UUID.randomUUID().toString(true);//通过UUID生成token,并去掉横线
        // Redis: token:access:{token} → userId，TTL 7200s
        String tokenKey = String.format(RedisConstants.TOKEN_KEY, token);
        stringRedisTemplate.opsForValue().set(tokenKey, user.getId().toString(),
                RedisConstants.TOKEN_TTL, TimeUnit.SECONDS);
        // 更新最后登录时间
        User updateUser = new User();
        updateUser.setId(user.getId());
        updateUser.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(updateUser);
        // 手机号脱敏：138****8000
        String maskedPhone = phone.replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
        // 构建返回VO
        UserLoginVO loginVO = UserLoginVO.builder()
                .userId(user.getId())
                .token(token)
                .phone(maskedPhone)
                .username(user.getUsername())
                .avatar(user.getAvatar())
                .gender(user.getGender())
                .role(user.getRole())
                .build();
        log.info("用户登录成功，userId={}", user.getId());
        return Result.ok(loginVO);
    }
    /**
     * 注册功能
     * @param userDTO
     * 注册参数，手机号、密码
     */
    @Override
    public Result<UserLoginVO> register(UserDTO userDTO) {
        //1.校验手机号格式和密码格式
        if (RegexUtils.isPhoneInvalid(userDTO.getPhone())) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号格式错误");
        }
        if (RegexUtils.isPasswordInvalid(userDTO.getPassword())) {
            return Result.error(ResultCode.BAD_REQUEST, "密码格式错误");
        }
        if (RegexUtils.isCodeInvalid(userDTO.getCode())) {
            return Result.error(ResultCode.BAD_REQUEST, "验证码格式错误");
        }
        //2.校验验证码
        String codeKey = String.format(RedisConstants.LOGIN_CODE_KEY, 1, userDTO.getPhone());
        String code = stringRedisTemplate.opsForValue().get(codeKey);
        if (code == null || !code.equals(userDTO.getCode())) {
            return Result.error(ResultCode.BAD_REQUEST, "验证码错误");
        }
        //3.检查该手机号是否已注册
        User existingUser = userMapper.queryByPhone(userDTO.getPhone());
        if (existingUser != null) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号已注册");
        }
        //4.BCrypt 加密密码
        String encryptedPassword = BCrypt.hashpw(userDTO.getPassword());
        //5.构建 User 对象，插入数据库
        User user = new User();
        user.setPhone(userDTO.getPhone()); // 设置手机号
        user.setUsername("用户" + userDTO.getPhone().substring(7)); // 默认用户名：用户+手机号后4位
        user.setPassword(encryptedPassword); // 设置加密后的密码
        user.setGender(0); // 默认性别为未知
        user.setRole(0); // 默认角色为普通用户
        user.setStatus(1); // 设置状态为正常
        user.setAvatar(""); // 默认头像为空
        user.setCreateTime(LocalDateTime.now()); // 设置创建时间
        user.setUpdateTime(LocalDateTime.now()); // 设置更新时间
        user.setLastLoginAt(LocalDateTime.now()); // 设置最后登录时间
        user.setDeleted(0); // 设置删除标志为0
        userMapper.insert(user);
        //6.删除已使用的验证码
        stringRedisTemplate.delete(codeKey);
        //7.生成 token 并写入 Redis
        String token = UUID.randomUUID().toString(true);
        String tokenKey = String.format(RedisConstants.TOKEN_KEY, token);
        stringRedisTemplate.opsForValue().set(tokenKey, user.getId().toString(),
                RedisConstants.TOKEN_TTL, TimeUnit.SECONDS);
        //8.手机号脱敏，构建 UserLoginVO 返回
        String maskedPhone = userDTO.getPhone().replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
        UserLoginVO loginVO = UserLoginVO.builder()
                .userId(user.getId())
                .token(token)
                .phone(maskedPhone)
                .username(user.getUsername())
                .avatar(user.getAvatar())
                .gender(user.getGender())
                .role(user.getRole())
                .build();
        log.info("用户注册成功，userId={}", user.getId());
        return Result.ok(loginVO);
    }
    /**
     * 退出登录功能
     */
    @Override
    public Result<Void> logout() {
        // 1. 从 ThreadLocal 取出当前用户 ID 和 token
        Long userId = BaseContext.getCurrentId();
        String token = BaseContext.getCurrentToken();

        // 2. 删除 Redis 中的 token，使其立即失效
        if (token != null) {
            String tokenKey = String.format(RedisConstants.TOKEN_KEY, token);
            stringRedisTemplate.delete(tokenKey);
            log.info("用户登出成功，userId={}", userId);
        } else {
            log.warn("用户登出时 token 为空，userId={}", userId);
        }

        // 3. 清理 ThreadLocal（RefreshInterceptor.afterCompletion 也会清理，这里做双重保障）
        BaseContext.removeCurrentId();
        BaseContext.removeCurrentToken();

        return Result.okWithMessage("已退出登录");
    }
    /**
     * 获取当前用户信息
     */
    @Override
    public Result<UserVO> getUserInfo() {
        // 1. 从 ThreadLocal 取出当前用户 ID
        Long userId = BaseContext.getCurrentId();

        // 2. 根据用户 ID 查询用户信息
        User user = userMapper.queryById(userId);
        if (user == null) {
            return Result.error(ResultCode.UNAUTHORIZED, "用户不存在");
        }
        String maskedPhone = user.getPhone().replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
        //3. 构建 UserVO 对象
        UserVO userVO = UserVO.builder()
                .phone(maskedPhone)
                .username(user.getUsername())
                .avatar(user.getAvatar())
                .gender(user.getGender())
                .build();
        // 4. 返回用户信息
        return Result.ok(userVO);
    }
    /**
     * 更新用户信息
     * @param userDTO
     */
    @Override
    public Result<Void> updateUserInfo(UserDTO userDTO) {
        // 1. 从 ThreadLocal 取出当前用户 ID
        Long userId = BaseContext.getCurrentId();

        User user = new User();
        BeanUtil.copyProperties(userDTO, user);
        user.setUpdateTime(LocalDateTime.now()); // 设置更新时间
        user.setId(userId); // 设置用户 ID
        userMapper.updateById(user);
        return Result.okWithMessage("用户信息更新成功");
    }
    /**
     * 更新用户密码
     * @param passwordDTO
     */
    @Override
    public Result<Void> updatePassword(PasswordDTO passwordDTO) {
        //1. 从 ThreadLocal 取出当前用户 ID
        Long userId = BaseContext.getCurrentId();
        //2.校验新密码格式
        if (RegexUtils.isPasswordInvalid(passwordDTO.getNewPassword())) {
            return Result.error(ResultCode.BAD_REQUEST, "新密码格式错误");
        }
        //3.校验旧密码
        User user = userMapper.queryById(userId);
        if (user == null) {
            return Result.error(ResultCode.UNAUTHORIZED, "用户未登录");
        }
        if (!BCrypt.checkpw(passwordDTO.getOldPassword(), user.getPassword())) {
            return Result.error(ResultCode.BAD_REQUEST, "原密码错误");
        }
        //4.更新密码（只更新密码字段，避免全字段覆盖）
        User updateUser = new User();
        updateUser.setId(userId);
        updateUser.setPassword(BCrypt.hashpw(passwordDTO.getNewPassword()));
        updateUser.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(updateUser);
        return Result.okWithMessage("密码更新成功");
    }
    /**
     * 短信找回密码
      * @param passwordResetDTO
     */
    @Override
    public Result<Void> resetPassword(PasswordResetDTO passwordResetDTO) {
        //1.校验手机号格式和密码格式
        if (RegexUtils.isPhoneInvalid(passwordResetDTO.getPhone())) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号格式错误");
        }
        if (RegexUtils.isPasswordInvalid(passwordResetDTO.getNewPassword())) {
            return Result.error(ResultCode.BAD_REQUEST, "密码格式错误");
        }
        if (RegexUtils.isCodeInvalid(passwordResetDTO.getCode())) {
            return Result.error(ResultCode.BAD_REQUEST, "验证码格式错误");
        }
        //2.校验验证码
        String codeKey = String.format(RedisConstants.LOGIN_CODE_KEY, 2, passwordResetDTO.getPhone());
        String code = stringRedisTemplate.opsForValue().get(codeKey);
        if (code == null || !code.equals(passwordResetDTO.getCode())) {
            return Result.error(ResultCode.BAD_REQUEST, "验证码错误");
        }
        //3.根据手机号查询用户
        User user = userMapper.queryByPhone(passwordResetDTO.getPhone());
        if (user == null) {
            return Result.error(ResultCode.BAD_REQUEST, "该手机号未注册");
        }
        //4.加密新密码并更新
        String encryptedNewPassword = BCrypt.hashpw(passwordResetDTO.getNewPassword());
        user.setPassword(encryptedNewPassword);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        //5.删除已使用的验证码
        stringRedisTemplate.delete(codeKey);
        log.info("密码重置成功，userId={}", user.getId());
        return Result.okWithMessage("密码重置成功");
    }
    /**
     * 修改手机号
     * @param phoneChangeDTO
     */
    @Override
    public Result<Void> updatePhone(PhoneChangeDTO phoneChangeDTO) {
        //1.校验手机号和验证码格式
        if (RegexUtils.isPhoneInvalid(phoneChangeDTO.getNewPhone())) {
            return Result.error(ResultCode.BAD_REQUEST, "手机号格式错误");
        }
        if (RegexUtils.isCodeInvalid(phoneChangeDTO.getCode())) {
            return Result.error(ResultCode.BAD_REQUEST, "验证码格式错误");
        }
        //2.校验验证码（type=3 表示修改绑定手机号）
        String codeKey = String.format(RedisConstants.LOGIN_CODE_KEY, 3, phoneChangeDTO.getNewPhone());
        String code = stringRedisTemplate.opsForValue().get(codeKey);
        if (code == null || !code.equals(phoneChangeDTO.getCode())) {
            return Result.error(ResultCode.BAD_REQUEST, "验证码错误,修改手机号失败");
        }
        //3.检查新手机号是否已被其他用户注册
        User existUser = userMapper.queryByPhone(phoneChangeDTO.getNewPhone());
        if (existUser != null) {
            return Result.error(ResultCode.BAD_REQUEST, "该手机号已被其他账号绑定");
        }
        //4.获取当前登录用户
        Long userId = BaseContext.getCurrentId();
        User currentUser = userMapper.queryById(userId);
        if (currentUser == null) {
            return Result.error(ResultCode.UNAUTHORIZED, "用户未登录");
        }
        //5.校验新手机号不能与旧手机号相同
        if (phoneChangeDTO.getNewPhone().equals(currentUser.getPhone())) {
            return Result.error(ResultCode.BAD_REQUEST, "新手机号不能与当前手机号相同");
        }
        //6.更新手机号
        currentUser.setPhone(phoneChangeDTO.getNewPhone());
        currentUser.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(currentUser);
        return Result.okWithMessage("手机号修改成功");
    }
    /**
     * 分页查询所有用户
     */
    @Override
    public Result<PageResult<UserVO>> getUserList(Integer page, Integer size, String phone, Integer status) {
        // 1. 参数校验与默认值
        if (page == null || page < 1) page = 1;
        if (size == null || size < 1) size = 10;
        size = Math.min(size, 100);// 最多返回 100 条记录
        // 2.@Todo 优化分页查询用户列表
        int offset = (page - 1) * size;
        List<User> users = userMapper.selectListByPage(offset, size, phone, status);
        long total = userMapper.countByPhoneAndStatus(phone, status);// 查询总条数
        //3. 转换VO
        List<UserVO> userVOs = users.stream()
                .map(user -> UserVO.builder()
                        .id(user.getId())
                        .phone(user.getPhone())
                        .username(user.getUsername())
                        .avatar(user.getAvatar())
                        .gender(user.getGender())
                        .role(user.getRole())
                        .status(user.getStatus())
                        .lastLoginAt(user.getLastLoginAt() != null ? user.getLastLoginAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null)
                        .createTime(user.getCreateTime() != null ? user.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null)
                        .build())
                .collect(Collectors.toList());
        //4. 构建分页结果
        PageResult<UserVO> pageResult = new PageResult<>();
        pageResult.setTotal(total);
        pageResult.setPages((int) Math.ceil((double) total / size));
        pageResult.setCurrent(page);
        pageResult.setSize(size);
        pageResult.setRecords(userVOs);
        //5. 返回结果
        return Result.ok(pageResult);
    }
    /**
     * 更新用户状态
     * @param id
     * @param status
     */
    @Override
    public Result updateStatus(Long id, Integer status) {
        //1. 校验用户是否存在
        User user = userMapper.queryById(id);
        if (user == null) {
            return Result.error(ResultCode.NOT_FOUND, "用户不存在");
        }
        //2. 更新用户状态
        user.setStatus(status);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        //3. 维护禁用用户集合（不删 token，由拦截器统一检查）
        if (status == 0) {
            // 禁用：加入黑名单
            stringRedisTemplate.opsForSet().add(RedisConstants.BANNED_USERS_KEY, String.valueOf(id));
        } else {
            // 解禁：移出黑名单
            stringRedisTemplate.opsForSet().remove(RedisConstants.BANNED_USERS_KEY, String.valueOf(id));
        }
        return Result.okWithMessage("用户状态更新成功");
    }
}
