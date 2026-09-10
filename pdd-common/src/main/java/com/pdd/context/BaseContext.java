package com.pdd.context;

public class BaseContext {

    private static final ThreadLocal<Long> threadLocal = new ThreadLocal<>();
    private static final ThreadLocal<String> tokenThreadLocal = new ThreadLocal<>();

    // ==================== userId ====================

    public static void setCurrentId(Long id) {
        threadLocal.set(id);
    }

    public static Long getCurrentId() {
        return threadLocal.get();
    }

    public static void removeCurrentId() {
        threadLocal.remove();
    }

    // ==================== token ====================

    public static void setCurrentToken(String token) {
        tokenThreadLocal.set(token);
    }

    public static String getCurrentToken() {
        return tokenThreadLocal.get();
    }

    public static void removeCurrentToken() {
        tokenThreadLocal.remove();
    }

}
