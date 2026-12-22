package com.target.ufs.product.v2;

import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.GuardCodeEnum;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.common.enums.LifecycleStageEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.util.DictCompatMapper;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * T00 基线：枚举数量、错误码、字典兼容映射。
 */
class V2BaselineTest {

    @Test
    void actionCodes_are22_andExcludeSaveDraft() {
        assertThat(ProductActionCodeEnum.values()).hasSize(22);
        assertThat(ProductActionCodeEnum.isValid("SAVE_DRAFT")).isFalse();

        Set<String> codes = new HashSet<>();
        for (ProductActionCodeEnum e : ProductActionCodeEnum.values()) {
            assertThat(e.getCode()).isNotBlank();
            assertThat(e.getLabel()).isNotBlank();
            assertThat(e.getPermissionCode()).isNotBlank();
            assertThat(codes.add(e.getCode())).as("动作码重复: %s", e.getCode()).isTrue();
        }
    }

    @Test
    void guardCodes_are19() {
        assertThat(GuardCodeEnum.values()).hasSize(19);
        assertThat(GuardCodeEnum.of("GUARD_FILE_INCOMPLETE")).isNotNull();
    }

    @Test
    void errorCodes_p01100ToP01111_exist() {
        Set<String> codes = new HashSet<>();
        Arrays.stream(ErrorCodeEnum.values()).forEach(e -> codes.add(e.getCode()));
        for (int i = 0; i <= 11; i++) {
            String code = String.format("P011%02d", i);
            assertThat(codes).as("缺少错误码 %s", code).contains(code);
        }
    }

    @Test
    void lifecycleEventType_hasCodes() {
        assertThat(LifecycleEventTypeEnum.values()).isNotEmpty();
        assertThat(LifecycleEventTypeEnum.values()).hasSize(36);
        assertThat(Arrays.stream(LifecycleEventTypeEnum.values()).allMatch(e -> e.getCode() != null)).isTrue();
    }

    @Test
    void auditOperationType_hasV2Codes() {
        Set<String> names = new HashSet<>();
        Arrays.stream(AuditOperationTypeEnum.values()).forEach(e -> names.add(e.name()));
        assertThat(names).contains("SUBMIT", "APPROVE", "REJECT", "SUSPEND", "RESUME",
                "CHANNEL_PUBLISH", "PARAM_PUBLISH", "QUOTA_OCCUPY", "APPROVAL_CALLBACK");
    }

    @Test
    void lifecycleStage_newCodesExist() {
        Set<String> codes = new HashSet<>();
        Arrays.stream(LifecycleStageEnum.values()).forEach(e -> codes.add(e.getCode()));
        assertThat(codes).contains("RESEARCH_ADMISSION", "ISSUANCE_PREP", "ISSUED");
    }

    @Test
    void dictCompat_stageMapping() {
        assertThat(DictCompatMapper.stageToNew("RESEARCH_PENDING")).isEqualTo("RESEARCH_ADMISSION");
        assertThat(DictCompatMapper.stageToNew("ISSUE_PREPARING")).isEqualTo("ISSUANCE_PREP");
        assertThat(DictCompatMapper.stageToNew("ON_SALE")).isEqualTo("ISSUED");
        assertThat(DictCompatMapper.stageToNew("IN_FORCE")).isEqualTo("ISSUED");
        assertThat(DictCompatMapper.stageToNew("UNKNOWN")).isEqualTo("UNKNOWN");
        assertThat(DictCompatMapper.stageToLegacy("ISSUED")).isEqualTo("ON_SALE");
    }

    @Test
    void dictCompat_themeFallback() {
        assertThat(DictCompatMapper.themeOf("warning", null)).isEqualTo("warning");
        assertThat(DictCompatMapper.themeOf(null, "#3E9C77")).isEqualTo("success");
        assertThat(DictCompatMapper.themeOf(null, "#D0972A")).isEqualTo("warning");
        assertThat(DictCompatMapper.themeOf(null, "#C62828")).isEqualTo("danger");
        assertThat(DictCompatMapper.themeOf(null, "#5A9BD5")).isEqualTo("info");
        assertThat(DictCompatMapper.themeOf(null, "#123456")).isEqualTo("default");
        assertThat(DictCompatMapper.themeOf("bogus", null)).isEqualTo("default");
    }

    @Test
    void dictCompat_normalizeUrgency() {
        assertThat(DictCompatMapper.normalizeUrgency("URGENT")).isEqualTo("URGENT");
        assertThat(DictCompatMapper.normalizeUrgency("important")).isEqualTo("IMPORTANT");
        assertThat(DictCompatMapper.normalizeUrgency(null)).isEqualTo("NORMAL");
        assertThat(DictCompatMapper.normalizeUrgency("x")).isEqualTo("NORMAL");
    }
}
