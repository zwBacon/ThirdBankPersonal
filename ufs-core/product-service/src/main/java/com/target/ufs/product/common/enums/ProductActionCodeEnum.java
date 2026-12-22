package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 产品中心 v2 动作码（22 个，契约 §3）。
 *
 * <p>SAVE_DRAFT 不在其中：草稿保存走旧 {@code PUT /products/{id}} / {@code POST /products}，
 * 后端不实现该 Handler（契约补充说明 1）。</p>
 */
@Getter
public enum ProductActionCodeEnum {

    SUBMIT_RESEARCH_ADMISSION("submit-research-admission", "提交研发准入", "PRODUCT_RESEARCH_SUBMIT"),
    SUBMIT_PRE_ISSUANCE("submit-pre-issuance", "提交发行前审批", "PRODUCT_PRE_ISSUANCE_SUBMIT"),
    LIST("list", "上架", "PRODUCT_LIST"),
    DELIST("delist", "下架", "PRODUCT_DELIST"),
    SUSPEND("suspend", "销售暂停", "PRODUCT_SUSPEND"),
    RESUME("resume", "销售恢复", "PRODUCT_RESUME"),
    PUBLISH_CHANNEL("publish-channel", "渠道发布", "PRODUCT_CHANNEL_PUBLISH"),
    INITIATE_CHANGE("initiate-change", "发起变更", "PRODUCT_CHANGE_INITIATE"),
    INITIATE_CORRECTION("initiate-correction", "发起更正", "PRODUCT_CORRECTION_INITIATE"),
    ISSUE_ESTABLISH("issue-establish", "期次成立", "PRODUCT_ISSUE_ESTABLISH"),
    ISSUE_FAIL("issue-fail", "期次未成立", "PRODUCT_ISSUE_FAIL"),
    TERMINATE("terminate", "终止", "PRODUCT_TERMINATE"),
    COMPLETE_PARAM("complete-param", "参数版本完成", "PRODUCT_PARAM_COMPLETE"),
    LOCK_PARAM("lock-param", "参数版本锁定", "PRODUCT_PARAM_LOCK"),
    PUBLISH_PARAM("publish-param", "参数版本发布", "PRODUCT_PARAM_PUBLISH"),
    ROLLBACK_PARAM("rollback-param", "参数版本回滚", "PRODUCT_PARAM_ROLLBACK"),
    VERIFY_ATTACHMENT("verify-attachment", "附件复核", "PRODUCT_FILE_VERIFY"),
    WAIVE_ATTACHMENT("waive-attachment", "附件豁免", "PRODUCT_FILE_WAIVE"),
    ADJUST_QUOTA("adjust-quota", "额度调整", "PRODUCT_QUOTA_ADJUST"),
    OCCUPY_QUOTA("occupy-quota", "额度占用", "PRODUCT_QUOTA_OCCUPY"),
    RELEASE_QUOTA("release-quota", "额度释放", "PRODUCT_QUOTA_RELEASE"),
    CONFIRM_QUOTA("confirm-quota", "额度确认", "PRODUCT_QUOTA_CONFIRM");

    private final String code;
    private final String label;
    private final String permissionCode;

    ProductActionCodeEnum(String code, String label, String permissionCode) {
        this.code = code;
        this.label = label;
        this.permissionCode = permissionCode;
    }

    public static ProductActionCodeEnum of(String code) {
        if (code == null) {
            return null;
        }
        for (ProductActionCodeEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
