package com.target.ydbank.config.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.DataScopeInterceptor;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.ModuleContext;
import com.target.ydbank.iam.core.TraceIdUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * 模块范围入口：R-021 要求所有平台能力查询按 module_code 隔离。
 * <p>
 * 普通用户只能在网关模块或其模块范围覆盖的模块内操作；超级管理员可显式指定任意模块或跨模块查看。
 * 跨模块能力一律通过本类显式开启，禁止以缺失 module_code 的方式放行。
 */
public final class ModuleScope {

    private static final Logger log = LoggerFactory.getLogger(ModuleScope.class);

    private ModuleScope() {
    }

    /**
     * 当前模块编码，缺失即报模块上下文缺失。
     */
    public static String current() {
        return ModuleContext.getRequired();
    }

    /**
     * 解析目标模块：未指定时取当前模块；指定其他模块时要求超级管理员或用户模块范围覆盖该模块，
     * 否则回退到网关签发的模块并记录审计，避免客户端借用显式 moduleCode 越过模块隔离。
     */
    public static String resolve(String requestedModuleCode) {
        String current = current();
        if (!StringUtils.hasText(requestedModuleCode)) {
            return current;
        }
        String target = requestedModuleCode.trim().toUpperCase(Locale.ROOT);
        if (target.equals(current)) {
            return current;
        }
        if (UserContextHolder.isSuperAdmin() || UserContextHolder.hasModuleScope(target)) {
            return target;
        }
        auditModuleFallback(target, current);
        return current;
    }

    /**
     * 记录模块越权回退审计：显式 moduleCode 未被用户模块范围覆盖时回退到网关签发值。
     */
    private static void auditModuleFallback(String requestedModuleCode, String gatewayModuleCode) {
        log.warn("模块隔离回退审计：userId={}, requestedModuleCode={}, gatewayModuleCode={}, traceId={}",
                UserContextHolder.get(), requestedModuleCode, gatewayModuleCode, TraceIdUtil.getTraceId());
    }

    /**
     * 在目标模块上下文中执行查询或写入。
     */
    public static <T> T inModule(String moduleCode, Supplier<T> action) {
        String current = ModuleContext.get();
        if (moduleCode.equals(current)) {
            return action.get();
        }
        return ModuleContext.call(moduleCode, action);
    }

    /**
     * 在显式旁路状态下执行跨模块查询，仅超级管理员可用。
     */
    public static <T> T acrossModules(Supplier<T> action) {
        requireSuperAdmin();
        return DataScopeInterceptor.callBypassed(action);
    }

    /**
     * 是否处于跨模块查看：仅超级管理员指定了其他模块或要求跨模块查询时为真。
     */
    public static boolean isCrossModule(String requestedModuleCode) {
        if (!StringUtils.hasText(requestedModuleCode)) {
            return false;
        }
        String current = ModuleContext.get();
        return !requestedModuleCode.trim().toUpperCase(Locale.ROOT).equals(current);
    }

    private static void requireSuperAdmin() {
        if (!UserContextHolder.isSuperAdmin()) {
            throw new BizException(ErrorCode.MODULE_ACCESS_DENIED);
        }
    }
}
