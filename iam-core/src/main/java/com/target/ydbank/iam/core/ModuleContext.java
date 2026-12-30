package com.target.ydbank.iam.core;

import java.util.function.Supplier;

/**
 * module_code 上下文。
 * <p>
 * 使用 {@link InheritableThreadLocal}：既具备当前线程内 ThreadLocal 的语义，
 * 又能在创建子线程时自动继承父线程的 module_code，供数据范围拦截器读取。
 * 线程池场景下必须在使用结束后显式 {@link #clear()}，避免上下文串用。
 */
public final class ModuleContext {

    private static final InheritableThreadLocal<String> MODULE_CODE_HOLDER = new InheritableThreadLocal<>() {
        @Override
        protected String childValue(String parentValue) {
            return parentValue;
        }
    };

    private ModuleContext() {
    }

    public static void set(String moduleCode) {
        if (moduleCode == null || moduleCode.isBlank()) {
            MODULE_CODE_HOLDER.remove();
            return;
        }
        MODULE_CODE_HOLDER.set(moduleCode);
    }

    public static String get() {
        return MODULE_CODE_HOLDER.get();
    }

    /**
     * 获取当前模块编码，缺失时抛出业务异常，避免跨模块数据越权。
     */
    public static String getRequired() {
        String moduleCode = MODULE_CODE_HOLDER.get();
        if (moduleCode == null || moduleCode.isBlank()) {
            throw new BizException(ErrorCode.MODULE_CONTEXT_MISSING);
        }
        return moduleCode;
    }

    public static boolean isPresent() {
        String moduleCode = MODULE_CODE_HOLDER.get();
        return moduleCode != null && !moduleCode.isBlank();
    }

    public static void clear() {
        MODULE_CODE_HOLDER.remove();
    }

    /**
     * 在指定 module_code 下执行有返回值的逻辑，执行结束后恢复原上下文。
     */
    public static <T> T call(String moduleCode, Supplier<T> action) {
        String previous = MODULE_CODE_HOLDER.get();
        set(moduleCode);
        try {
            return action.get();
        } finally {
            restore(previous);
        }
    }

    /**
     * 在指定 module_code 下执行无返回值的逻辑，执行结束后恢复原上下文。
     */
    public static void run(String moduleCode, Runnable action) {
        String previous = MODULE_CODE_HOLDER.get();
        set(moduleCode);
        try {
            action.run();
        } finally {
            restore(previous);
        }
    }

    private static void restore(String previous) {
        if (previous == null) {
            MODULE_CODE_HOLDER.remove();
        } else {
            MODULE_CODE_HOLDER.set(previous);
        }
    }
}
