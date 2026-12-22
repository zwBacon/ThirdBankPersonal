package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 动作 guard 子码（19 个，契约 §2.4）。
 *
 * <p>出口位置：{@code Result.data.guardErrors[].code}；HTTP 仍 200，业务码 P01100。</p>
 */
@Getter
public enum GuardCodeEnum {

    GUARD_STATE("GUARD_STATE", "当前状态不允许该操作"),
    GUARD_APPROVAL_PENDING("GUARD_APPROVAL_PENDING", "存在进行中的审批"),
    GUARD_APPROVAL_NOT_APPROVED("GUARD_APPROVAL_NOT_APPROVED", "依赖的审批尚未通过"),
    GUARD_PARAM_NOT_PUBLISHED("GUARD_PARAM_NOT_PUBLISHED", "参数版本未发布"),
    GUARD_PARAM_NOT_LOCKED("GUARD_PARAM_NOT_LOCKED", "参数版本未锁定"),
    GUARD_FILE_INCOMPLETE("GUARD_FILE_INCOMPLETE", "销售文件 1+9 不完整"),
    GUARD_EFFECTIVE_DATE("GUARD_EFFECTIVE_DATE", "生效区间不合法"),
    GUARD_QUOTA_INSUFFICIENT("GUARD_QUOTA_INSUFFICIENT", "可用额度不足"),
    GUARD_QUOTA_NOT_CONFIGURED("GUARD_QUOTA_NOT_CONFIGURED", "额度未配置"),
    GUARD_CHANNEL_QUOTA_NOT_CONFIGURED("GUARD_CHANNEL_QUOTA_NOT_CONFIGURED", "渠道额度未配置"),
    GUARD_NO_DISPLAYABLE_ISSUE("GUARD_NO_DISPLAYABLE_ISSUE", "无可展示期次"),
    GUARD_ISSUE_QUOTA_EXCEED("GUARD_ISSUE_QUOTA_EXCEED", "期次额度超出产品总额度"),
    GUARD_SALES_SUSPENDED("GUARD_SALES_SUSPENDED", "销售已暂停"),
    GUARD_ACTIVE_CHANGE_OR_CORRECTION("GUARD_ACTIVE_CHANGE_OR_CORRECTION", "存在进行中的变更或更正"),
    GUARD_IDENTITY_FIELD_READONLY("GUARD_IDENTITY_FIELD_READONLY", "身份字段只读"),
    GUARD_FIELD_RULE("GUARD_FIELD_RULE", "字段规则校验未通过"),
    GUARD_UNSETTLED_QUOTA("GUARD_UNSETTLED_QUOTA", "存在未结清的额度冻结"),
    GUARD_CATALOG_MAPPING_MISSING("GUARD_CATALOG_MAPPING_MISSING", "产品目录映射缺失"),
    GUARD_TEMPLATE_VERSION_INVALID("GUARD_TEMPLATE_VERSION_INVALID", "文档模板版本不可用");

    private final String code;
    private final String message;

    GuardCodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public static GuardCodeEnum of(String code) {
        if (code == null) {
            return null;
        }
        for (GuardCodeEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}
