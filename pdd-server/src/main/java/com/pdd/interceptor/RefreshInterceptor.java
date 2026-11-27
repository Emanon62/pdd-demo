package com.pdd.interceptor;

import com.pdd.constant.RedisConstants;
import com.pdd.context.BaseContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.TimeUnit;

/**
 * Token 刷新拦截器（第一层，拦截所有路径）
 * 职责：提取请求头中的 Token → 查 Redis → 刷新 TTL → 存入 ThreadLocal
 * 永远返回 true，不拦截任何请求。鉴权由 JwtTokenInterceptor 负责。
 */
@Slf4j
@Component
public class RefreshInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate stringRedisTemplate;

    public RefreshInterceptor(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 1. 从 Header 提取 Token
        String token = request.getHeader("Authorization");
        if (!StringUtils.hasText(token) || !token.startsWith("Bearer ")) {
            // 无 Token，放行（公开接口或未登录用户）
            return true;
        }
        token = token.substring(7); // 去掉 "Bearer " 前缀

        // 2. 查 Redis 是否存在
        String tokenKey = String.format(RedisConstants.TOKEN_KEY, token);
        String userIdStr = stringRedisTemplate.opsForValue().get(tokenKey);//从Redis中获取userId
        if (!StringUtils.hasText(userIdStr)) {
            // Token 不存在或已过期，放行（由 JwtTokenInterceptor 返回 401）
            return true;
        }

        // 3. 检查用户是否被禁用
        if (Boolean.TRUE.equals(stringRedisTemplate.opsForSet().isMember(RedisConstants.BANNED_USERS_KEY, userIdStr))) {
            // 被禁用：清理 token，不再刷新 TTL
            stringRedisTemplate.delete(tokenKey);
            return true;
        }

        // 4. 刷新 TTL（滑动过期）
        stringRedisTemplate.expire(tokenKey, RedisConstants.TOKEN_TTL, TimeUnit.SECONDS);

        // 5. 存入 ThreadLocal，供后续拦截器和业务代码使用
        BaseContext.setCurrentId(Long.valueOf(userIdStr));
        BaseContext.setCurrentToken(token);

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 清理 ThreadLocal，防止内存泄漏
        BaseContext.removeCurrentId();
        BaseContext.removeCurrentToken();
    }
}
