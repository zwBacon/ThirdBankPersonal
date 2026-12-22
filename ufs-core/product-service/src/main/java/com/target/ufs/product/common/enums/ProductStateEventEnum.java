package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 三维状态机事件码（§5.2 表 + WITHDRAW 预留）。
 */
@Getter
public enum ProductStateEventEnum {

    CREATE("CREATE"),                       // 创建
    SUBMIT_RESEARCH("SUBMIT_RESEARCH"),     // 提交研发准入
    APPROVE_RESEARCH("APPROVE_RESEARCH"),   // 研发准入通过
    REJECT_RESEARCH("REJECT_RESEARCH"),     // 研发准入驳回
    SUBMIT_ISSUE("SUBMIT_ISSUE"),           // 提交发行准入
    APPROVE_ISSUE("APPROVE_ISSUE"),         // 发行准入通过
    REJECT_ISSUE("REJECT_ISSUE"),           // 发行准入驳回
    ON_SHELF("ON_SHELF"),                   // 上架执行成功
    OFF_SHELF("OFF_SHELF"),                 // 下架执行成功
    CHANGE_APPROVED_RESHELVE("CHANGE_APPROVED_RESHELVE"), // 变更通过 + 重上架
    TERMINATE("TERMINATE"),                 // 终止
    WITHDRAW("WITHDRAW");                   // 撤回审批（预留）

    private final String code;

    ProductStateEventEnum(String code) { this.code = code; }
}
