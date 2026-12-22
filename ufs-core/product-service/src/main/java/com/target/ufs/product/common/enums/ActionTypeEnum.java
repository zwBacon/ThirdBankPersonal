package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 状态机可执行动作枚举（v2.0.0 新增）。
 * <p>由 {@code ProductStatusMachine.getActions(status, userContext)} 返回，前端据此渲染按钮。</p>
 * <p>对应 PRODUCT_BACKEND v2.0.1 §11.4。</p>
 */
@Getter
public enum ActionTypeEnum {

    EDIT("EDIT", "编辑"),
    DELETE("DELETE", "删除"),
    COPY("COPY", "复制"),
    SUBMIT("SUBMIT", "提交"),
    WITHDRAW("WITHDRAW", "撤回"),
    REVIEW("REVIEW", "审核"),
    ISSUE("ISSUE", "启动发行"),
    ON_SHELF("ON_SHELF", "上架"),
    OFF_SHELF("OFF_SHELF", "下架"),
    ACTIVATE("ACTIVATE", "启用"),
    DEACTIVATE("DEACTIVATE", "停用"),
    SAVE_AS_TEMPLATE("SAVE_AS_TEMPLATE", "保存为模板"),
    EXPORT("EXPORT", "导出"),
    TERMINATE("TERMINATE", "终止");

    private final String code;
    private final String desc;

    ActionTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ActionTypeEnum of(String code) {
        if (code == null) return null;
        for (ActionTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
