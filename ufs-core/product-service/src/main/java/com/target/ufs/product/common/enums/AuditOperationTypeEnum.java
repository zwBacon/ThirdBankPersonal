package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 审计操作类型枚举（文档 5.1 auditOperationType）。
 * <p>用于 {@code AuditLogServiceImpl.typeCount} 与 {@code AurumAuditLog.operationType}。</p>
 */
@Getter
public enum AuditOperationTypeEnum {

    CREATE("CREATE", "新增"),
    UPDATE("UPDATE", "修改"),
    DELETE("DELETE", "删除"),
    ON_SHELF("ON_SHELF", "上架"),
    OFF_SHELF("OFF_SHELF", "下架"),
    RATE_CHANGE("RATE_CHANGE", "利率变更"),
    QUOTA_ADJUST("QUOTA_ADJUST", "额度调整"),
    EXPORT("EXPORT", "导出"),

    /* ==================== v2.2 动作审计（契约 §2.4） ==================== */
    SUBMIT("SUBMIT", "提交审批"),
    APPROVE("APPROVE", "审批通过"),
    REJECT("REJECT", "审批驳回"),
    WITHDRAW("WITHDRAW", "撤回"),
    SUSPEND("SUSPEND", "销售暂停"),
    RESUME("RESUME", "销售恢复"),
    CHANNEL_PUBLISH("CHANNEL_PUBLISH", "渠道发布"),
    CHANGE_INITIATE("CHANGE_INITIATE", "发起变更"),
    CORRECTION_INITIATE("CORRECTION_INITIATE", "发起更正"),
    ISSUE_ESTABLISH("ISSUE_ESTABLISH", "期次成立"),
    ISSUE_FAIL("ISSUE_FAIL", "期次未成立"),
    TERMINATE("TERMINATE", "终止"),
    PARAM_COMPLETE("PARAM_COMPLETE", "参数版本完成"),
    PARAM_LOCK("PARAM_LOCK", "参数版本锁定"),
    PARAM_PUBLISH("PARAM_PUBLISH", "参数版本发布"),
    PARAM_ROLLBACK("PARAM_ROLLBACK", "参数版本回滚"),
    FILE_GENERATE("FILE_GENERATE", "文件生成"),
    FILE_UPLOAD("FILE_UPLOAD", "文件上传"),
    FILE_VERIFY("FILE_VERIFY", "文件复核"),
    FILE_WAIVE("FILE_WAIVE", "文件豁免"),
    QUOTA_OCCUPY("QUOTA_OCCUPY", "额度占用"),
    QUOTA_RELEASE("QUOTA_RELEASE", "额度释放"),
    QUOTA_CONFIRM("QUOTA_CONFIRM", "额度确认"),
    APPROVAL_CALLBACK("APPROVAL_CALLBACK", "审批回调");

    private final String code;
    private final String desc;

    AuditOperationTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static AuditOperationTypeEnum of(String code) {
        if (code == null) return null;
        for (AuditOperationTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
