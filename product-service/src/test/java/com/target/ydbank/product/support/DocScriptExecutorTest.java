package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 取数脚本执行器单元测试：R-029 仅已注册脚本、白名单表、参数绑定与超时上限；
 * R-030 运行时禁止执行自由输入 SQL。
 */
class DocScriptExecutorTest {

    private DocScriptExecutor executor;

    @BeforeEach
    void setUp() {
        DocScriptRegistry registry = new DocScriptRegistry(List.of(
                new TableScript("GOOD_SCRIPT", List.of("prd_product")),
                new TableScript("BAD_TABLE_SCRIPT", List.of("sys_user")),
                new SlowScript()));
        executor = new DocScriptExecutor(registry);
    }

    @Test
    @DisplayName("R-030：未注册脚本一律拒绝执行")
    void shouldRejectUnknownScript() {
        BizException exception = assertThrows(BizException.class,
                () -> executor.execute("UNKNOWN_SCRIPT", Map.of("productId", "1")));

        assertEquals(ErrorCode.DOC_SCRIPT_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("R-029：脚本访问非白名单表拒绝执行")
    void shouldRejectNonWhitelistedTable() {
        BizException exception = assertThrows(BizException.class,
                () -> executor.execute("BAD_TABLE_SCRIPT", Map.of("productId", "1")));

        assertEquals(ErrorCode.DOC_SCRIPT_SQL_FORBIDDEN.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("R-030：未声明参数拒绝执行")
    void shouldRejectUndeclaredParam() {
        BizException exception = assertThrows(BizException.class,
                () -> executor.execute("GOOD_SCRIPT", Map.of("productId", "1", "sql", "select 1")));

        assertEquals(ErrorCode.DOC_SCRIPT_PARAM_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("R-030：参数取值携带 SQL 片段拒绝执行")
    void shouldRejectSqlFragmentParam() {
        BizException exception = assertThrows(BizException.class,
                () -> executor.execute("GOOD_SCRIPT", Map.of("productId", "1 or 1=1; drop")));

        assertEquals(ErrorCode.DOC_SCRIPT_SQL_FORBIDDEN.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("R-029：参数绑定后执行脚本并返回字段值")
    void shouldExecuteRegisteredScript() {
        Map<String, String> result = executor.execute("GOOD_SCRIPT", Map.of("productId", "9001"));

        assertEquals("9001", result.get("productId"));
    }

    @Test
    @DisplayName("R-029：脚本执行超过超时上限即失败")
    void shouldTimeoutSlowScript() {
        BizException exception = assertThrows(BizException.class,
                () -> executor.execute("SLOW_SCRIPT", Map.of("productId", "9001")));

        assertEquals(ErrorCode.DOC_SCRIPT_TIMEOUT.getCode(), exception.getCode());
    }

    /**
     * 测试用脚本：声明指定白名单表并回显参数。
     */
    private static class TableScript implements DocDataScript {

        private final String code;

        private final List<String> tables;

        TableScript(String code, List<String> tables) {
            this.code = code;
            this.tables = tables;
        }

        @Override
        public String getCode() {
            return code;
        }

        @Override
        public String getName() {
            return code;
        }

        @Override
        public String getDescription() {
            return "仅用于单元测试";
        }

        @Override
        public List<String> getParamCodes() {
            return List.of("productId");
        }

        @Override
        public List<String> getOutputFields() {
            return List.of("productId");
        }

        @Override
        public List<String> getWhitelistedTables() {
            return tables;
        }

        @Override
        public Map<String, String> execute(Map<String, String> params) {
            return Map.of("productId", params.get("productId"));
        }
    }

    /**
     * 测试用脚本：模拟执行超时。
     */
    private static class SlowScript extends TableScript {

        SlowScript() {
            super("SLOW_SCRIPT", List.of("prd_product"));
        }

        @Override
        public Map<String, String> execute(Map<String, String> params) {
            try {
                Thread.sleep(5000L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            return Map.of();
        }
    }
}
