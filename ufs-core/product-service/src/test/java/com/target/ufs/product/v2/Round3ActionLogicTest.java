package com.target.ufs.product.v2;

import com.target.ufs.product.common.enums.GuardCodeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.service.v2.ApprovalCallbackService;
import com.target.ufs.product.service.v2.ActionMatrix;
import com.target.ufs.product.service.v2.ParamVersionCommandService;
import com.target.ufs.product.service.v2.action.handler.AttachmentActionHandlers;
import com.target.ufs.product.service.v2.action.handler.LifecycleActionHandlers;
import com.target.ufs.product.service.v2.action.handler.QuotaActionHandlers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T20：第 3 轮纯逻辑验收（回调分发 / 参数五态 / 幂等边界 / 额度精算）。
 */
class Round3ActionLogicTest {

    // ==================== 回调分发表 ====================

    @Test
    @DisplayName("研发准入：通过→发行准备，驳回→研发准入，撤回→草稿")
    void researchAdmissionTransitions() {
        assertEquals("ISSUANCE_PREP",
                ApprovalCallbackService.transitionOf("RESEARCH_ADMISSION", "APPROVED").stage());
        assertEquals("RESEARCH_ADMISSION",
                ApprovalCallbackService.transitionOf("RESEARCH_ADMISSION", "REJECTED").stage());
        assertEquals("DRAFT",
                ApprovalCallbackService.transitionOf("RESEARCH_ADMISSION", "WITHDRAWN").stage());
        assertNull(ApprovalCallbackService.transitionOf("RESEARCH_ADMISSION", "CANCELLED").approvalStatus());
    }

    @Test
    @DisplayName("发行前：通过→ISSUED/NOT_LISTED/NOT_ON_SALE + 参数 LOCKED→PUBLISHED")
    void preIssuanceApprovedTransition() {
        ApprovalCallbackService.Transition t =
                ApprovalCallbackService.transitionOf("PRE_ISSUANCE", "APPROVED");
        assertEquals("ISSUED", t.stage());
        assertEquals("NOT_LISTED", t.listingStatus());
        assertEquals("NOT_ON_SALE", t.salesStatus());
        assertEquals("LOCKED", t.paramFrom());
        assertEquals("PUBLISHED", t.paramTo());
    }

    @Test
    @DisplayName("发行前驳回/撤回：参数 LOCKED→COMPLETED，回发行准备")
    void preIssuanceRejectedTransition() {
        ApprovalCallbackService.Transition rejected =
                ApprovalCallbackService.transitionOf("PRE_ISSUANCE", "REJECTED");
        assertEquals("ISSUANCE_PREP", rejected.stage());
        assertEquals("COMPLETED", rejected.paramTo());
        ApprovalCallbackService.Transition withdrawn =
                ApprovalCallbackService.transitionOf("PRE_ISSUANCE", "WITHDRAWN");
        assertEquals("ISSUANCE_PREP", withdrawn.stage());
        assertEquals("COMPLETED", withdrawn.paramTo());
    }

    @Test
    @DisplayName("更正：通过只动参数与审批，不改身份字段生命周期")
    void correctionTransition() {
        ApprovalCallbackService.Transition t =
                ApprovalCallbackService.transitionOf("PRE_ISSUANCE_CORRECTION", "APPROVED");
        assertNull(t.stage());
        assertEquals("APPROVED", t.approvalStatus());
        assertEquals("LOCKED", t.paramFrom());
        assertEquals("COMPLETED", t.paramTo());
    }

    @Test
    @DisplayName("变更：三种结果都保持 UNLISTED（上架仍需重新操作）")
    void changeKeepsDelisted() {
        for (String result : Set.of("APPROVED", "REJECTED", "WITHDRAWN")) {
            assertEquals("UNLISTED",
                    ApprovalCallbackService.transitionOf("CHANGE", result).listingStatus());
        }
    }

    @Test
    @DisplayName("未知审批类型不分发")
    void unknownApprovalType() {
        assertNull(ApprovalCallbackService.transitionOf("UNKNOWN", "APPROVED"));
    }

    // ==================== 参数版本五态 ====================

    @Test
    @DisplayName("参数版本：正向五态可迁移，逆向/跳跃不可")
    void paramVersionStateMachine() {
        assertTrue(ParamVersionCommandService.canTransit("CONFIGURING", "COMPLETED"));
        assertTrue(ParamVersionCommandService.canTransit("COMPLETED", "LOCKED"));
        assertTrue(ParamVersionCommandService.canTransit("LOCKED", "PUBLISHED"));
        assertTrue(ParamVersionCommandService.canTransit("PUBLISHED", "ARCHIVED"));
        assertFalse(ParamVersionCommandService.canTransit("CONFIGURING", "LOCKED"));
        assertFalse(ParamVersionCommandService.canTransit("LOCKED", "CONFIGURING"));
        assertFalse(ParamVersionCommandService.canTransit("ARCHIVED", "PUBLISHED"));
    }

    // ==================== 附件豁免 ====================

    @Test
    @DisplayName("WAIVED 必须 reason≥10 且 approvalRef 非空")
    void waiveValidation() {
        AttachmentActionHandlers.validateWaive("资料缺失客户无法提供", "AP20260101000001");
        assertThrows(V2BizException.class,
                () -> AttachmentActionHandlers.validateWaive("太短", "AP20260101000001"));
        assertThrows(V2BizException.class,
                () -> AttachmentActionHandlers.validateWaive("资料缺失客户无法提供", " "));
    }

    // ==================== 额度精算 ====================

    @Test
    @DisplayName("冻结记录：部分结清 PARTIAL，全额结清 CLOSED")
    void freezeSettlement() {
        Map<String, String> partial =
                QuotaActionHandlers.settlePreview("1000.00", "300.00", "200.00");
        assertEquals("500.00", partial.get("remaining"));
        assertEquals("PARTIAL", partial.get("status"));

        Map<String, String> closed =
                QuotaActionHandlers.settlePreview("1000.00", "600.00", "400.00");
        assertEquals("0.00", closed.get("remaining"));
        assertEquals("CLOSED", closed.get("status"));
    }

    // ==================== 动作矩阵 / 枚举 ====================

    @Test
    @DisplayName("22 个动作码且 LIST 不校验参数/额度锁定前置")
    void actionMatrixBasics() {
        assertEquals(22, ProductActionCodeEnum.values().length);

        Set<GuardCodeEnum> listGuards = ActionMatrix.guardsOf(ProductActionCodeEnum.LIST);
        assertTrue(listGuards.contains(GuardCodeEnum.GUARD_NO_DISPLAYABLE_ISSUE));
        assertTrue(listGuards.contains(GuardCodeEnum.GUARD_QUOTA_INSUFFICIENT));
        assertFalse(listGuards.contains(GuardCodeEnum.GUARD_PARAM_NOT_LOCKED));

        Set<GuardCodeEnum> lockGuards = ActionMatrix.guardsOf(ProductActionCodeEnum.LOCK_PARAM);
        assertFalse(lockGuards.contains(GuardCodeEnum.GUARD_QUOTA_NOT_CONFIGURED));
    }

    @Test
    @DisplayName("生命周期动作→事件映射覆盖关键节点")
    void lifecycleEventMapping() {
        Map<String, String> mapping = LifecycleActionHandlers.eventOf();
        assertEquals("LIST", mapping.get("list"));
        assertEquals("ISSUE_ESTABLISHED", mapping.get("issue-establish"));
        assertEquals("RAISING", LifecycleActionHandlers.raisingRequired());
        assertNotNull(mapping.get("terminate"));
    }
}
