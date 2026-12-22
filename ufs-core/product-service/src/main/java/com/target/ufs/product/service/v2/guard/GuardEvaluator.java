package com.target.ufs.product.service.v2.guard;

import com.target.ufs.product.common.enums.GuardCodeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.service.v2.ActionMatrix;
import com.target.ufs.product.service.v2.guard.GuardRule.Violation;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * guard 求值器：只读接口与动作接口共用。
 */
@Component
public class GuardEvaluator {

    private final Map<GuardCodeEnum, GuardRule> rules = new EnumMap<>(GuardCodeEnum.class);

    public GuardEvaluator() {
        register(new GuardRules.StateRule());
        register(new GuardRules.ApprovalPendingRule());
        register(new GuardRules.ApprovalNotApprovedRule());
        register(new GuardRules.ParamNotPublishedRule());
        register(new GuardRules.ParamNotLockedRule());
        register(new GuardRules.FileIncompleteRule());
        register(new GuardRules.EffectiveDateRule());
        register(new GuardRules.QuotaInsufficientRule());
        register(new GuardRules.QuotaNotConfiguredRule());
        register(new GuardRules.ChannelQuotaNotConfiguredRule());
        register(new GuardRules.NoDisplayableIssueRule());
        register(new GuardRules.IssueQuotaExceedRule());
        register(new GuardRules.SalesSuspendedRule());
        register(new GuardRules.ActiveChangeRule());
        register(new GuardRules.IdentityFieldReadonlyRule());
        register(new GuardRules.FieldRuleRule());
        register(new GuardRules.UnsettledQuotaRule());
        register(new GuardRules.CatalogMappingRule());
        register(new GuardRules.TemplateVersionRule());
    }

    private void register(GuardRule rule) {
        rules.put(rule.code(), rule);
    }

    /**
     * 求值某动作；返回空列表表示放行。
     */
    public List<Violation> evaluate(ProductActionCodeEnum action, GuardContext ctx) {
        ActionMatrix.ActionSpec spec = ActionMatrix.spec(action);
        ctx.setStageAllowed(spec.stage().test(ctx));
        List<Violation> violations = new ArrayList<>();
        for (GuardCodeEnum code : spec.guards()) {
            GuardRule rule = rules.get(code);
            if (rule == null) {
                continue;
            }
            Violation v = rule.test(ctx);
            if (v != null) {
                violations.add(v);
            }
        }
        return violations;
    }

    public boolean allows(ProductActionCodeEnum action, GuardContext ctx) {
        return evaluate(action, ctx).isEmpty();
    }
}
