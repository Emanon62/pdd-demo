package com.pdd.config;

import com.pdd.interceptor.JwtTokenInterceptor;
import com.pdd.interceptor.RefreshInterceptor;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@Slf4j
public class WebMvcConfiguration implements WebMvcConfigurer {

    @Resource
    private JwtTokenInterceptor jwtTokenInterceptor;

    @Resource
    private RefreshInterceptor refreshInterceptor;

    /**
     * 注册拦截器（顺序决定执行顺序）
     * 1. RefreshInterceptor —— 拦截所有路径，提取Token、刷新Redis TTL、设置ThreadLocal
     * 2. JwtTokenInterceptor —— 拦截受保护路径，检查ThreadLocal决定是否放行
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 第一层：Token 刷新（所有路径，永远放行）
        registry.addInterceptor(refreshInterceptor)
                .addPathPatterns("/**")// 所有路径，永远放行
                .order(0);

        // 第二层：鉴权拦截（排除公开接口）
        registry.addInterceptor(jwtTokenInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/user/login",
                        "/user/code",
                        "/user/register",
                        "/user/password/reset",
                        "/user/category/list",
                        "/user/shop/list",
                        "/user/shop/search",
                        "/user/shop/*",
                        "/user/seckill/list",
                        "/user/comment/list/*",
                        "/admin/**",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/webjars/**"
                )
                .order(1);

        log.info("拦截器注册完成：RefreshInterceptor(全部路径) → JwtTokenInterceptor(排除公开接口)");
    }
}
