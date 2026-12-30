package com.target.ydbank.product.support;

import com.target.ydbank.product.dto.IssueCompletenessVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 完整性校验引擎单元测试：R-025 必填清单与校验规则共同判定，未完成项逐项返回。
 */
class IssueCompletenessEngineTest {

    private final IssueCompletenessEngine engine = new IssueCompletenessEngine();

    @Test
    @DisplayName("必填未填写：判定不完整并返回必填项")
    void shouldReportRequiredMissing() {
        List<PrdFieldDef> defs = List.of(def("issueStartDate", "发行起始日", "DATE", 1, null));

        IssueCompletenessVO result = engine.check(defs, Map.of());

        assertFalse(result.isComplete());
        assertEquals(1, result.getTotalCount());
        assertEquals(0, result.getCompletedCount());
        assertEquals("REQUIRED", result.getItems().get(0).getReason());
        assertEquals("发行起始日", result.getItems().get(0).getFieldName());
    }

    @Test
    @DisplayName("校验规则：min 与 max 越界即判定未完成")
    void shouldValidateNumericRange() {
        List<PrdFieldDef> defs = List.of(
                def("raiseLimit", "募集上限", "AMOUNT", 1, "min=100;max=1000"));

        IssueCompletenessVO result = engine.check(defs, Map.of("raiseLimit", "2000"));

        assertFalse(result.isComplete());
        assertEquals("RULE", result.getItems().get(0).getReason());
        assertTrue(result.getItems().get(0).getMessage().contains("1000"));
    }

    @Test
    @DisplayName("校验规则：regex 与 enum 不满足即判定未完成")
    void shouldValidateRegexAndEnum() {
        List<PrdFieldDef> defs = List.of(
                def("prodFeature", "产品性质", "STRING", 0, "enum=STANDARD,SPECIAL"),
                def("rateCode", "利率方案", "STRING", 0, "regex=^R[0-9]{3}$"));

        IssueCompletenessVO result = engine.check(defs,
                Map.of("prodFeature", "OTHER", "rateCode", "X001"));

        assertFalse(result.isComplete());
        assertEquals(2, result.getItems().size());
        assertEquals("RULE", result.getItems().get(0).getReason());
        assertEquals("RULE", result.getItems().get(1).getReason());
    }

    @Test
    @DisplayName("取值格式非法：数值型字段非数值即判定未完成")
    void shouldReportInvalidValue() {
        List<PrdFieldDef> defs = List.of(def("execRate", "执行利率", "RATE", 0, null));

        IssueCompletenessVO result = engine.check(defs, Map.of("execRate", "abc"));

        assertFalse(result.isComplete());
        assertEquals("INVALID", result.getItems().get(0).getReason());
    }

    @Test
    @DisplayName("非必填留空跳过校验，全部满足即判定完整")
    void shouldBeCompleteWhenAllSatisfied() {
        List<PrdFieldDef> defs = List.of(
                def("issueStartDate", "发行起始日", "DATE", 1, null),
                def("remark", "备注", "STRING", 0, "maxLength=10"));

        IssueCompletenessVO result = engine.check(defs, Map.of("issueStartDate", "2026-01-01"));

        assertTrue(result.isComplete());
        assertEquals(2, result.getTotalCount());
        assertEquals(2, result.getCompletedCount());
        assertTrue(result.getItems().isEmpty());
    }

    private PrdFieldDef def(String fieldCode, String fieldName, String dataType, int requiredFlag,
                            String validateRule) {
        PrdFieldDef def = new PrdFieldDef();
        def.setFieldCode(fieldCode);
        def.setFieldName(fieldName);
        def.setDataType(dataType);
        def.setStage("ISSUE");
        def.setGroupName("发行日期信息");
        def.setRequiredFlag(requiredFlag);
        def.setValidateRule(validateRule);
        def.setStatus("ENABLED");
        def.setSortNo(10);
        return def;
    }
}
