package com.target.ydbank.product.support;

/**
 * 当前登录用户上下文（线程内），由 {@code RequestContextFilter} 写入，供审计字段填充、
 * 数据范围过滤与 Feign 调用透传读取。
 * <p>
 * 身份只认网关签发的 {@code X-User-Id} 与 {@code X-Super-Admin}，禁止信任前端传入（R-037、R-038）。
 */
public final class UserContextHolder {

    private static final ThreadLocal<Long> CURRENT_USER_ID = new ThreadLocal<>();

    private static final ThreadLocal<Boolean> SUPER_ADMIN = new ThreadLocal<>();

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

    public static void setSuperAdmin(boolean superAdmin) {
        if (superAdmin) {
            SUPER_ADMIN.set(Boolean.TRUE);
        } else {
            SUPER_ADMIN.remove();
        }
    }

    /**
     * 是否超级管理员：产品台账数据范围过滤据此决定是否查看全部产品。
     */
    public static boolean isSuperAdmin() {
        return Boolean.TRUE.equals(SUPER_ADMIN.get());
    }

    public static void clear() {
        CURRENT_USER_ID.remove();
        SUPER_ADMIN.remove();
    }
}
