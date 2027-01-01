package com.target.ydbank.config.support;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 当前登录用户上下文（线程内），由 {@code RequestContextFilter} 写入，供审计字段填充与授权判定读取。
 * <p>
 * 身份只认网关签发的 {@code X-User-Id}、{@code X-Super-Admin} 与 {@code X-Module-Scopes}，禁止信任前端传入。
 */
public final class UserContextHolder {

    private static final ThreadLocal<Long> CURRENT_USER_ID = new ThreadLocal<>();

    private static final ThreadLocal<Boolean> SUPER_ADMIN = new ThreadLocal<>();

    private static final ThreadLocal<Set<String>> MODULE_SCOPES = new ThreadLocal<>();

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
     * 是否超级管理员：用于跨模块查看的显式旁路判定。
     */
    public static boolean isSuperAdmin() {
        return Boolean.TRUE.equals(SUPER_ADMIN.get());
    }

    /**
     * 写入网关签发的可管理模块范围。
     */
    public static void setModuleScopes(Collection<String> moduleScopes) {
        if (moduleScopes == null || moduleScopes.isEmpty()) {
            MODULE_SCOPES.remove();
            return;
        }
        MODULE_SCOPES.set(moduleScopes.stream()
                .filter(scope -> scope != null && !scope.isBlank())
                .map(scope -> scope.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet()));
    }

    /**
     * 当前用户模块范围是否覆盖目标模块。
     */
    public static boolean hasModuleScope(String moduleCode) {
        if (moduleCode == null || moduleCode.isBlank()) {
            return false;
        }
        Set<String> scopes = MODULE_SCOPES.get();
        return scopes != null && scopes.contains(moduleCode.trim().toUpperCase(Locale.ROOT));
    }

    public static void clear() {
        CURRENT_USER_ID.remove();
        SUPER_ADMIN.remove();
        MODULE_SCOPES.remove();
    }
}
