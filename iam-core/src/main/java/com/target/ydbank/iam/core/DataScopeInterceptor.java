package com.target.ydbank.iam.core;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * 数据范围拦截器：对平台能力表自动追加 module_code 条件，实现模块间数据隔离。
 * <p>
 * 仅拦截配置了模块归属的表（默认前缀 {@code plt_}），其余表不追加条件。
 * module_code 取值来自 {@link ModuleContext}，缺失时抛 {@link ErrorCode#MODULE_CONTEXT_MISSING}，禁止全量查询。
 */
public class DataScopeInterceptor extends TenantLineInnerInterceptor {

    /** 模块归属字段 */
    public static final String MODULE_CODE_COLUMN = "module_code";

    /** 默认纳入模块隔离的表前缀 */
    public static final List<String> DEFAULT_SCOPED_TABLE_PREFIXES = List.of("plt_");

    /**
     * 显式旁路开关：超级管理员跨模块查看时由业务层主动开启，禁止以缺失 module_code 的方式放行。
     */
    private static final ThreadLocal<Boolean> BYPASS_HOLDER = new ThreadLocal<>();

    private final List<String> scopedTablePrefixes;

    public DataScopeInterceptor() {
        this(DEFAULT_SCOPED_TABLE_PREFIXES);
    }

    public DataScopeInterceptor(Collection<String> scopedTablePrefixes) {
        super(new ModuleScopeHandler(List.copyOf(scopedTablePrefixes)));
        this.scopedTablePrefixes = List.copyOf(scopedTablePrefixes);
    }

    public List<String> getScopedTablePrefixes() {
        return scopedTablePrefixes;
    }

    /**
     * 是否处于显式旁路状态。
     */
    public static boolean isBypassed() {
        return Boolean.TRUE.equals(BYPASS_HOLDER.get());
    }

    /**
     * 开启或关闭显式旁路；仅超级管理员跨模块查看等已授权的场景允许调用。
     */
    public static void setBypass(boolean bypass) {
        if (bypass) {
            BYPASS_HOLDER.set(Boolean.TRUE);
        } else {
            BYPASS_HOLDER.remove();
        }
    }

    /**
     * 清除旁路状态，请求结束时必须调用。
     */
    public static void clearBypass() {
        BYPASS_HOLDER.remove();
    }

    /**
     * 在旁路状态下执行有返回值的查询，执行结束后恢复原状态。
     */
    public static <T> T callBypassed(Supplier<T> action) {
        boolean previous = isBypassed();
        setBypass(true);
        try {
            return action.get();
        } finally {
            setBypass(previous);
        }
    }

    /**
     * 模块范围判定：只有带模块归属的平台能力表需要追加条件。
     */
    private static final class ModuleScopeHandler implements TenantLineHandler {

        private final List<String> scopedTablePrefixes;

        private ModuleScopeHandler(List<String> scopedTablePrefixes) {
            this.scopedTablePrefixes = scopedTablePrefixes;
        }

        @Override
        public Expression getTenantId() {
            return new StringValue(ModuleContext.getRequired());
        }

        @Override
        public String getTenantIdColumn() {
            return MODULE_CODE_COLUMN;
        }

        @Override
        public boolean ignoreTable(String tableName) {
            if (isBypassed()) {
                return true;
            }
            if (tableName == null || tableName.isBlank()) {
                return true;
            }
            String normalized = tableName.toLowerCase(Locale.ROOT);
            return scopedTablePrefixes.stream().noneMatch(normalized::startsWith);
        }
    }
}
