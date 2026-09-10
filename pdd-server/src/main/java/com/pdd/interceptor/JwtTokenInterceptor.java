package com.pdd.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pdd.context.BaseContext;
import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 鉴权拦截器（第二层，拦截受保护路径）
 * 职责：检查 ThreadLocal 中是否有 userId，没有则返回 401
 * 依赖 RefreshInterceptor 先执行并将用户信息存入 ThreadLocal
 */
@Slf4j
@Component
public class JwtTokenInterceptor implements HandlerInterceptor {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 检查 ThreadLocal 中是否有 userId（由 RefreshInterceptor 设置）
        Long userId = BaseContext.getCurrentId();
        if (userId == null) {
            // 未登录或 Token 已过期
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE); // 设置响应内容类型为 JSON
            response.setCharacterEncoding(StandardCharsets.UTF_8.name()); // 设置响应字符编码为 UTF-8
            try {
                Result<Void> result = Result.error(ResultCode.UNAUTHORIZED);
                // 将结果写入响应体
                response.getWriter().write(OBJECT_MAPPER.writeValueAsString(result));
            } catch (Exception e) {
                log.error("写入401响应失败", e);
            }
            return false;
        }
        return true;
    }
}
