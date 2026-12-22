package com.target.ufs.product.service.v2.guard;

import com.target.ufs.product.common.enums.GuardCodeEnum;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.service.v2.guard.GuardRule.Violation;

import java.math.BigDecimal;

/**
 * 19 个 guard 规则实现。
 *
 * <p>全部无状态、纯函数，可直接 new 出来单测。为避免 19 个文件分散评审，
 * 统一收敛在本类的静态嵌套类中；新增规则按同样模式追加一个嵌套类并注册到 {@code GuardEvaluator}。</p>
 */
public final class GuardRules {

    private GuardRules() {
    }

    /** 1. 阶段前置：由 ActionMatrix 计算 stageAllowed。 */
    public static class StateRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_STATE;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isStageAllowed() ? null
                    : Violation.of(GuardCodeEnum.GUARD_STATE, "LIFECYCLE_STAGE");
        }
    }

    /** 2. 存在进行中审批。 */
    public static class ApprovalPendingRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_APPROVAL_PENDING;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isApprovalPending()
                    ? Violation.of(GuardCodeEnum.GUARD_APPROVAL_PENDING, "CURRENT_APPROVAL")
                    : null;
        }
    }

    /** 3. 依赖审批未通过。 */
    public static class ApprovalNotApprovedRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_APPROVAL_NOT_APPROVED;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isApprovalApproved() ? null
                    : Violation.of(GuardCodeEnum.GUARD_APPROVAL_NOT_APPROVED, "CURRENT_APPROVAL");
        }
    }

    /** 4. 参数版本未发布。 */
    public static class ParamNotPublishedRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_PARAM_NOT_PUBLISHED;
        }

        @Override
        public Violation test(GuardContext ctx) {
            AurumProduct p = ctx.getProduct();
            if (p == null || !"ISSUED".equals(p.getLifecycleStage())) {
                return null;
            }
            return ctx.isParamPublished() ? null
                    : Violation.of(GuardCodeEnum.GUARD_PARAM_NOT_PUBLISHED, "CURRENT_PARAM_VERSION");
        }
    }

    /** 5. 参数版本未锁定。 */
    public static class ParamNotLockedRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_PARAM_NOT_LOCKED;
        }

        @Override
        public Violation test(GuardContext ctx) {
            AurumProductParamVersion v = ctx.getCurrentParamVersion();
            if (v == null) {
                return Violation.of(GuardCodeEnum.GUARD_PARAM_NOT_LOCKED, "PARAM_VERSION");
            }
            return "LOCKED".equals(v.getParamVersionStatus()) ? null
                    : Violation.of(GuardCodeEnum.GUARD_PARAM_NOT_LOCKED, "PARAM_VERSION");
        }
    }

    /** 6. 1+9 不完整。 */
    public static class FileIncompleteRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_FILE_INCOMPLETE;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isFileComplete() ? null
                    : Violation.of(GuardCodeEnum.GUARD_FILE_INCOMPLETE, "COMPLETENESS_1_9_STATUS");
        }
    }

    /** 7. 生效区间非法。 */
    public static class EffectiveDateRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_EFFECTIVE_DATE;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isEffectiveDateValid() ? null
                    : Violation.of(GuardCodeEnum.GUARD_EFFECTIVE_DATE, "EFFECTIVE_DATE");
        }
    }

    /** 8. 可用额度不足。 */
    public static class QuotaInsufficientRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_QUOTA_INSUFFICIENT;
        }

        @Override
        public Violation test(GuardContext ctx) {
            if (!ctx.isQuotaControl() || ctx.getQuotaAvailable() == null) {
                return null;
            }
            return ctx.getQuotaAvailable().compareTo(BigDecimal.ZERO) > 0 ? null
                    : Violation.of(GuardCodeEnum.GUARD_QUOTA_INSUFFICIENT, "QUOTA_AVAILABLE");
        }
    }

    /** 9. 额度未配置。 */
    public static class QuotaNotConfiguredRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_QUOTA_NOT_CONFIGURED;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isQuotaControl() && !ctx.isQuotaConfigured()
                    ? Violation.of(GuardCodeEnum.GUARD_QUOTA_NOT_CONFIGURED, "QUOTA")
                    : null;
        }
    }

    /** 10. 渠道额度未配置。 */
    public static class ChannelQuotaNotConfiguredRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_CHANNEL_QUOTA_NOT_CONFIGURED;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isQuotaControl() && !ctx.isChannelQuotaConfigured()
                    ? Violation.of(GuardCodeEnum.GUARD_CHANNEL_QUOTA_NOT_CONFIGURED, "CHANNEL_QUOTA")
                    : null;
        }
    }

    /** 11. 无可展示期次（RAISING 即可，不要求已成立）。 */
    public static class NoDisplayableIssueRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_NO_DISPLAYABLE_ISSUE;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.getDisplayableIssueCount() > 0 ? null
                    : Violation.of(GuardCodeEnum.GUARD_NO_DISPLAYABLE_ISSUE, "ISSUE");
        }
    }

    /** 12. 期次额度超额。 */
    public static class IssueQuotaExceedRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_ISSUE_QUOTA_EXCEED;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isIssueQuotaExceeded()
                    ? Violation.of(GuardCodeEnum.GUARD_ISSUE_QUOTA_EXCEED, "ISSUE_QUOTA")
                    : null;
        }
    }

    /** 13. 销售已暂停。 */
    public static class SalesSuspendedRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_SALES_SUSPENDED;
        }

        @Override
        public Violation test(GuardContext ctx) {
            AurumProduct p = ctx.getProduct();
            return p != null && "SUSPENDED".equals(p.getSalesStatus())
                    ? Violation.of(GuardCodeEnum.GUARD_SALES_SUSPENDED, "SALES_STATUS")
                    : null;
        }
    }

    /** 14. 存在进行中的变更/更正。 */
    public static class ActiveChangeRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_ACTIVE_CHANGE_OR_CORRECTION;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isActiveChangeOrCorrection()
                    ? Violation.of(GuardCodeEnum.GUARD_ACTIVE_CHANGE_OR_CORRECTION, "CHANGE")
                    : null;
        }
    }

    /** 15. 身份字段只读。 */
    public static class IdentityFieldReadonlyRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_IDENTITY_FIELD_READONLY;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isIdentityFieldTouched()
                    ? Violation.of(GuardCodeEnum.GUARD_IDENTITY_FIELD_READONLY, "IDENTITY_FIELD")
                    : null;
        }
    }

    /** 16. 字段规则未通过。 */
    public static class FieldRuleRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_FIELD_RULE;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isFieldRulePassed() ? null
                    : Violation.of(GuardCodeEnum.GUARD_FIELD_RULE, "FIELDS");
        }
    }

    /** 17. 存在未结清冻结。 */
    public static class UnsettledQuotaRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_UNSETTLED_QUOTA;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isUnsettledQuota()
                    ? Violation.of(GuardCodeEnum.GUARD_UNSETTLED_QUOTA, "FREEZE_RECORD")
                    : null;
        }
    }

    /** 18. 目录映射缺失。 */
    public static class CatalogMappingRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_CATALOG_MAPPING_MISSING;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isCatalogMapped() ? null
                    : Violation.of(GuardCodeEnum.GUARD_CATALOG_MAPPING_MISSING, "CATALOG_NODE");
        }
    }

    /** 19. 模板版本不可用。 */
    public static class TemplateVersionRule implements GuardRule {
        @Override
        public GuardCodeEnum code() {
            return GuardCodeEnum.GUARD_TEMPLATE_VERSION_INVALID;
        }

        @Override
        public Violation test(GuardContext ctx) {
            return ctx.isTemplateValid() ? null
                    : Violation.of(GuardCodeEnum.GUARD_TEMPLATE_VERSION_INVALID, "TEMPLATE_VERSION");
        }
    }
}
