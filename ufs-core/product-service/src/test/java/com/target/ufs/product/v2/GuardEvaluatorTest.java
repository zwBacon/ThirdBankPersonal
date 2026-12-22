package com.target.ufs.product.v2;

import com.target.ufs.product.common.enums.GuardCodeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.service.v2.ActionMatrix;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.guard.GuardEvaluator;
import com.target.ufs.product.service.v2.guard.GuardRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * T01/T02：22 动作矩阵 + 19 条 guard 规则。
 */
class GuardEvaluatorTest {

    private final GuardEvaluator evaluator = new GuardEvaluator();

    @Test
    void actionMatrix_coversAllActions_withPermission() {
        assertThat(ActionMatrix.all()).hasSize(22);
        for (ProductActionCodeEnum action : ActionMatrix.all()) {
            assertThat(ActionMatrix.spec(action).guards()).isNotEmpty();
            assertThat(ActionMatrix.guardsOf(action)).isNotEmpty();
            assertThat(action.getPermissionCode()).isNotBlank();
        }
    }

    @Test
    void list_allowed_whenIssuedAndQuotaControlOff_evenWithoutEstablishedIssue() {
        AurumProduct p = product("ISSUED", "NOT_LISTED", "NORMAL");
        GuardContext ctx = GuardContext.builder()
                .product(p)
                .displayableIssueCount(1)   // RAISING 即可，不要求已成立
                .raisingIssueCount(1)
                .paramPublished(true)
                .quotaControl(false)
                .build();

        assertThat(evaluator.evaluate(ProductActionCodeEnum.LIST, ctx)).isEmpty();
    }

    @Test
    void list_blocked_whenStageNotIssued() {
        GuardContext ctx = GuardContext.builder()
                .product(product("RESEARCH_ADMISSION", "NOT_LISTED", "NORMAL"))
                .displayableIssueCount(1)
                .paramPublished(true)
                .quotaControl(false)
                .build();

        assertThat(codes(evaluator.evaluate(ProductActionCodeEnum.LIST, ctx)))
                .contains(GuardCodeEnum.GUARD_STATE.getCode());
    }

    @Test
    void list_blocked_whenNoDisplayableIssue() {
        GuardContext ctx = GuardContext.builder()
                .product(product("ISSUED", "NOT_LISTED", "NORMAL"))
                .displayableIssueCount(0)
                .paramPublished(true)
                .quotaControl(false)
                .build();

        assertThat(codes(evaluator.evaluate(ProductActionCodeEnum.LIST, ctx)))
                .contains(GuardCodeEnum.GUARD_NO_DISPLAYABLE_ISSUE.getCode());
    }

    @Test
    void list_blocked_whenSalesSuspended() {
        GuardContext ctx = GuardContext.builder()
                .product(product("ISSUED", "LISTED", "SUSPENDED"))
                .displayableIssueCount(1)
                .paramPublished(true)
                .quotaControl(false)
                .build();

        assertThat(codes(evaluator.evaluate(ProductActionCodeEnum.LIST, ctx)))
                .contains(GuardCodeEnum.GUARD_SALES_SUSPENDED.getCode());
    }

    @Test
    void submitPreIssuance_blocked_whenFileIncomplete() {
        AurumProductParamVersion v = new AurumProductParamVersion();
        v.setParamVersionStatus("LOCKED");
        GuardContext ctx = GuardContext.builder()
                .product(product("ISSUANCE_PREP", "NOT_LISTED", "NORMAL"))
                .currentParamVersion(v)
                .fileComplete(false)
                .quotaControl(true)
                .quotaConfigured(true)
                .build();

        assertThat(codes(evaluator.evaluate(ProductActionCodeEnum.SUBMIT_PRE_ISSUANCE, ctx)))
                .contains(GuardCodeEnum.GUARD_FILE_INCOMPLETE.getCode());
    }

    @Test
    void submitPreIssuance_blocked_whenParamNotLocked() {
        AurumProductParamVersion v = new AurumProductParamVersion();
        v.setParamVersionStatus("COMPLETED");
        GuardContext ctx = GuardContext.builder()
                .product(product("ISSUANCE_PREP", "NOT_LISTED", "NORMAL"))
                .currentParamVersion(v)
                .fileComplete(true)
                .quotaControl(true)
                .quotaConfigured(true)
                .build();

        assertThat(codes(evaluator.evaluate(ProductActionCodeEnum.SUBMIT_PRE_ISSUANCE, ctx)))
                .contains(GuardCodeEnum.GUARD_PARAM_NOT_LOCKED.getCode());
    }

    @Test
    void lockParam_onlyChecksCompleteness_not19Files() {
        AurumProductParamVersion v = new AurumProductParamVersion();
        v.setParamVersionStatus("COMPLETED");
        GuardContext ctx = GuardContext.builder()
                .product(product("ISSUANCE_PREP", "NOT_LISTED", "NORMAL"))
                .currentParamVersion(v)
                .fileComplete(false)   // 锁定不校验 1+9
                .build();

        assertThat(evaluator.evaluate(ProductActionCodeEnum.LOCK_PARAM, ctx)).isEmpty();
    }

    @Test
    void occupyQuota_blocked_whenNoAvailableAmount() {
        GuardContext ctx = GuardContext.builder()
                .product(product("ISSUED", "LISTED", "NORMAL"))
                .quotaControl(true)
                .quotaConfigured(true)
                .quotaAvailable(BigDecimal.ZERO)
                .build();

        assertThat(codes(evaluator.evaluate(ProductActionCodeEnum.OCCUPY_QUOTA, ctx)))
                .contains(GuardCodeEnum.GUARD_QUOTA_INSUFFICIENT.getCode());
    }

    @Test
    void occupyQuota_blocked_whenQuotaNotConfigured() {
        GuardContext ctx = GuardContext.builder()
                .product(product("ISSUED", "LISTED", "NORMAL"))
                .quotaControl(true)
                .quotaConfigured(false)
                .build();

        assertThat(codes(evaluator.evaluate(ProductActionCodeEnum.OCCUPY_QUOTA, ctx)))
                .contains(GuardCodeEnum.GUARD_QUOTA_NOT_CONFIGURED.getCode());
    }

    @Test
    void terminate_blocked_whenUnsettledQuota() {
        GuardContext ctx = GuardContext.builder()
                .product(product("ISSUED", "LISTED", "NORMAL"))
                .unsettledQuota(true)
                .build();

        assertThat(codes(evaluator.evaluate(ProductActionCodeEnum.TERMINATE, ctx)))
                .contains(GuardCodeEnum.GUARD_UNSETTLED_QUOTA.getCode());
    }

    @Test
    void initiateChange_requiresDelisted() {
    }

    // ==================== helpers ====================

    private AurumProduct product(String stage, String listing, String sales) {
        AurumProduct p = new AurumProduct();
        p.setProductCode("PRD_TEST");
        p.setLifecycleStage(stage);
        p.setGlobalListingStatus(listing);
        p.setSalesStatus(sales);
        return p;
    }

    private List<String> codes(List<GuardRule.Violation> violations) {
        return violations.stream().map(GuardRule.Violation::code).toList();
    }
}
