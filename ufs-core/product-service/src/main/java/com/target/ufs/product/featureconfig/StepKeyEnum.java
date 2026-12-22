package com.target.ufs.product.featureconfig;

import lombok.Getter;

/**
 * 向导步骤枚举（5 + 1，与 WizardStateService.STEPS / aurum_field_rule_config.ext_json.step 完全对齐）。
 *
 * <p>code 前缀 STEP_ 是为了与数据库存量 ext_json.step 保持一致（避免数据迁移）。</p>
 */
@Getter
public enum StepKeyEnum {

    STEP_1_IDENTITY("STEP_1_IDENTITY", "基础与分类信息"),
    STEP_2_CLASSIFICATION("STEP_2_CLASSIFICATION", "发行与期限信息"),
    STEP_3_SUITABILITY("STEP_3_SUITABILITY", "金额与额度信息"),
    STEP_4_ISSUANCE("STEP_4_ISSUANCE", "利率与计息信息"),
    STEP_5_COMPLIANCE("STEP_5_COMPLIANCE", "支取、续存与类型专属"),
    POST_APPROVAL("postApproval", "审批后补录");

    private final String code;
    private final String desc;

    StepKeyEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static StepKeyEnum of(String code) {
        if (code == null) return null;
        for (StepKeyEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
