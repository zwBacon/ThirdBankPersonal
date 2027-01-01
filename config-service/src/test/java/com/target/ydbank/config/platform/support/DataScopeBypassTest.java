package com.target.ydbank.config.platform.support;

import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.DataScopeInterceptor;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.ModuleContext;
import com.target.ydbank.config.support.ModuleScope;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 数据范围拦截器与模块范围入口验证：
 * 超管跨模块查看走显式旁路，模块上下文缺失时一律拒绝，不以缺失 module_code 放行。
 */
class DataScopeBypassTest {

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
        UserContextHolder.clear();
        DataScopeInterceptor.clearBypass();
    }

    @Test
    @DisplayName("显式旁路：开启后生效，callBypassed 结束后恢复原状态")
    void bypassShouldBeExplicitAndRestorable() {
        assertFalse(DataScopeInterceptor.isBypassed());

        List<String> result = DataScopeInterceptor.callBypassed(() -> {
            assertTrue(DataScopeInterceptor.isBypassed());
            return List.of("CONFIG", "PRODUCT");
        });

        assertEquals(2, result.size());
        assertFalse(DataScopeInterceptor.isBypassed(), "旁路状态不得泄漏到调用方");

        DataScopeInterceptor.setBypass(true);
        assertTrue(DataScopeInterceptor.isBypassed());
        DataScopeInterceptor.clearBypass();
        assertFalse(DataScopeInterceptor.isBypassed());
    }

    @Test
    @DisplayName("模块上下文缺失：不因缺失 module_code 放行，直接抛模块上下文缺失")
    void missingModuleContextShouldFail() {
        BizException exception = assertThrows(BizException.class, ModuleScope::current);

        assertEquals(ErrorCode.MODULE_CONTEXT_MISSING.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("跨模块入口：非超管且模块范围未覆盖时回退到网关模块并记录审计")
    void crossModuleShouldFallbackWhenModuleScopeNotCovered() {
        ModuleContext.set("PRODUCT");

        String resolved = ModuleScope.resolve("CONFIG");

        assertEquals("PRODUCT", resolved, "未被模块范围覆盖时回退到网关签发模块");
        assertEquals("PRODUCT", ModuleContext.get(), "回退不得切换模块上下文");
    }

    @Test
    @DisplayName("跨模块入口：用户模块范围覆盖目标模块时采纳显式 moduleCode")
    void crossModuleShouldBeAllowedWhenModuleScopeCovered() {
        ModuleContext.set("PRODUCT");
        UserContextHolder.setModuleScopes(List.of("PRODUCT", "CONFIG"));

        String resolved = ModuleScope.resolve("CONFIG");

        assertEquals("CONFIG", resolved);
        String observed = ModuleScope.inModule(resolved, ModuleContext::get);
        assertEquals("CONFIG", observed);
        assertEquals("PRODUCT", ModuleContext.get(), "目标模块执行结束后恢复网关模块");
    }

    @Test
    @DisplayName("跨模块入口：超管指定其他模块时在目标模块上下文执行并恢复")
    void crossModuleShouldSwitchAndRestoreContext() {
        ModuleContext.set("PRODUCT");
        UserContextHolder.setSuperAdmin(true);

        String observed = ModuleScope.inModule(ModuleScope.resolve("CONFIG"), ModuleContext::get);

        assertEquals("CONFIG", observed);
        assertEquals("PRODUCT", ModuleContext.get());
        assertEquals("PRODUCT", ModuleScope.resolve(null));
    }

    @Test
    @DisplayName("跨模块旁路：非超管调用 acrossModules 被拒绝")
    void acrossModulesShouldRequireSuperAdmin() {
        ModuleContext.set("PRODUCT");

        BizException exception = assertThrows(BizException.class,
                () -> ModuleScope.acrossModules(() -> "x"));

        assertEquals(ErrorCode.MODULE_ACCESS_DENIED.getCode(), exception.getCode());
        assertFalse(DataScopeInterceptor.isBypassed());
    }
}
