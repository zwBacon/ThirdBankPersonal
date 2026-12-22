package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 生命周期事件类型（aurum_product_lifecycle.event_type，契约 §2.13）。
 *
 * <p>中文只来自字典 LIFECYCLE_EVENT，本枚举仅提供 code。</p>
 */
@Getter
public enum LifecycleEventTypeEnum {

    SUBMIT_RESEARCH("SUBMIT_RESEARCH", "提交研发准入"),
    APPROVE_RESEARCH("APPROVE_RESEARCH", "研发准入通过"),
    REJECT_RESEARCH("REJECT_RESEARCH", "研发准入驳回"),
    WITHDRAW_RESEARCH("WITHDRAW_RESEARCH", "研发准入撤回"),
    SUBMIT_PRE_ISSUANCE("SUBMIT_PRE_ISSUANCE", "提交发行前审批"),
    APPROVE_PRE_ISSUANCE("APPROVE_PRE_ISSUANCE", "发行前审批通过"),
    REJECT_PRE_ISSUANCE("REJECT_PRE_ISSUANCE", "发行前审批驳回"),
    WITHDRAW_PRE_ISSUANCE("WITHDRAW_PRE_ISSUANCE", "发行前审批撤回"),
    LIST("LIST", "上架"),
    DELIST("DELIST", "下架"),
    SUSPEND("SUSPEND", "销售暂停"),
    RESUME("RESUME", "销售恢复"),
    PUBLISH_CHANNEL("PUBLISH_CHANNEL", "渠道发布"),
    CHANGE_INITIATE("CHANGE_INITIATE", "发起变更"),
    CHANGE_APPROVED("CHANGE_APPROVED", "变更通过"),
    CHANGE_REJECTED("CHANGE_REJECTED", "变更驳回"),
    CHANGE_WITHDRAWN("CHANGE_WITHDRAWN", "变更撤回"),
    CORRECTION_INITIATE("CORRECTION_INITIATE", "发起更正"),
    CORRECTION_APPROVED("CORRECTION_APPROVED", "更正通过"),
    CORRECTION_REJECTED("CORRECTION_REJECTED", "更正驳回"),
    CORRECTION_WITHDRAWN("CORRECTION_WITHDRAWN", "更正撤回"),
    ISSUE_ESTABLISHED("ISSUE_ESTABLISHED", "期次成立"),
    ISSUE_FAILED("ISSUE_FAILED", "期次未成立"),
    TERMINATE_ISSUE("TERMINATE_ISSUE", "期次终止"),
    TERMINATE_PRODUCT("TERMINATE_PRODUCT", "产品终止"),
    PARAM_COMPLETED("PARAM_COMPLETED", "参数版本完成"),
    PARAM_LOCKED("PARAM_LOCKED", "参数版本锁定"),
    PARAM_PUBLISHED("PARAM_PUBLISHED", "参数版本发布"),
    PARAM_ROLLBACK("PARAM_ROLLBACK", "参数版本回滚"),
    ATTACHMENT_VERIFIED("ATTACHMENT_VERIFIED", "附件复核"),
    ATTACHMENT_WAIVED("ATTACHMENT_WAIVED", "附件豁免"),
    QUOTA_ADJUSTED("QUOTA_ADJUSTED", "额度调整"),
    QUOTA_OCCUPIED("QUOTA_OCCUPIED", "额度占用"),
    QUOTA_RELEASED("QUOTA_RELEASED", "额度释放"),
    QUOTA_CONFIRMED("QUOTA_CONFIRMED", "额度确认"),
    APPROVAL_CALLBACK("APPROVAL_CALLBACK", "审批回调");

    private final String code;
    private final String label;

    LifecycleEventTypeEnum(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static LifecycleEventTypeEnum of(String code) {
        if (code == null) {
            return null;
        }
        for (LifecycleEventTypeEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }
}
