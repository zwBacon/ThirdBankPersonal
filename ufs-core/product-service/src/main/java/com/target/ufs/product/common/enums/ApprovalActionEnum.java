package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 审批动作枚举（文档 3.26.4 action）。
 * <p>用于 {@code ApprovalServiceImpl.handle} 的 action 校验与状态流转。</p>
 */
@Getter
public enum ApprovalActionEnum {

    APPROVE("APPROVE", "通过"),
    REJECT("REJECT", "驳回"),
    TRANSFER("TRANSFER", "转办");

    private final String code;
    private final String desc;

    ApprovalActionEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ApprovalActionEnum of(String code) {
        if (code == null) return null;
        for (ApprovalActionEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
