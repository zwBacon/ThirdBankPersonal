package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 审批状态（三维之一）。中文走字典 APPROVAL_STATUS。 */
@Getter
public enum ApprovalStatusEnum {

    DRAFT("DRAFT"),
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    WITHDRAWN("WITHDRAWN"),
    CANCELLED("CANCELLED"),
    REJECTED("REJECTED");

    private final String code;

    ApprovalStatusEnum(String code) { this.code = code; }

    public static ApprovalStatusEnum of(String code) {
        for (ApprovalStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }
}
