package com.target.ydbank.gateway.support;

/**
 * 当前登录用户上下文（线程内），由 {@code RequestContextFilter} 写入，供审计字段填充读取。
 * <p>
 * 线程池场景使用结束后必须 {@link #clear()}，避免上下文串用。
 */
public final class UserContextHolder {

    private static final ThreadLocal<Long> CURRENT_USER_ID = new ThreadLocal<>();

    private UserContextHolder() {
    }

    public static void set(Long userId) {
        if (userId == null) {
            CURRENT_USER_ID.remove();
            return;
        }
        CURRENT_USER_ID.set(userId);
    }

    public static Long get() {
        return CURRENT_USER_ID.get();
    }

    public static void clear() {
        CURRENT_USER_ID.remove();
    }
}
