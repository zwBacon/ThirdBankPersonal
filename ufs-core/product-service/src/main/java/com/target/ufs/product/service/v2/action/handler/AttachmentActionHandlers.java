package com.target.ufs.product.service.v2.action.handler;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.entity.config.AttachmentRuleConfig;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.sale.AurumSaleFile;
import com.target.ufs.product.mapper.config.AttachmentRuleConfigMapper;
import com.target.ufs.product.mapper.sale.AurumSaleFileMapper;
import com.target.ufs.product.service.v2.action.AbstractActionHandler;
import com.target.ufs.product.service.v2.action.ActionRequest;
import com.target.ufs.product.service.v2.action.ActionResponse;
import com.target.ufs.product.service.v2.action.ActionSupport;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.support.LifecycleEventWriter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * T13 / T16：1+9 复核与豁免 Handler。
 *
 * <p>WAIVED 必须带 {@code reason(≥10 字) + approvalRef}（验收 §9.7）。</p>
 */
public final class AttachmentActionHandlers {

    private AttachmentActionHandlers() {
    }

    // ==================== 17. verify-attachment ====================

    @Component
    public static class VerifyAttachmentHandler extends AbstractActionHandler {
        private final AurumSaleFileMapper saleFileMapper;

        public VerifyAttachmentHandler(ActionSupport support, AurumSaleFileMapper saleFileMapper) {
            super(support);
            this.saleFileMapper = saleFileMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.VERIFY_ATTACHMENT;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            String itemCode = s.required(req, "itemCode");
            String result = s.required(req, "result").toUpperCase();
            if (!"PASSED".equals(result) && !"FAILED".equals(result)) {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        s.fieldErrors("result", "ONLY_PASSED_OR_FAILED"));
            }

            AurumSaleFile file = findFile(p, itemCode, s.str(req, "fileId"));
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            file.setVerifyStatus(result);
            file.setReviewer(s.userContext().getOperatorIdStr());
            file.setReviewTime(s.now());
            saleFileMapper.updateById(file);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.ATTACHMENT_VERIFIED,
                    "附件复核", itemCode + ":" + result);
            s.audit(action(), AuditOperationTypeEnum.FILE_VERIFY, p,
                    "附件复核", itemCode, result);

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }

        private AurumSaleFile findFile(AurumProduct p, String itemCode, String fileId) {
            AurumSaleFile file = null;
            if (fileId != null && !fileId.isBlank()) {
                file = saleFileMapper.selectById(fileId);
            }
            if (file == null) {
                file = saleFileMapper.selectOne(Wrappers.<AurumSaleFile>lambdaQuery()
                        .eq(AurumSaleFile::getProductId, p.getProductCode())
                        .eq(AurumSaleFile::getParamVersionId, p.getCurrentParamVersionId())
                        .eq(AurumSaleFile::getFileType, itemCode)
                        .last("limit 1"));
            }
            if (file == null) {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        s.fieldErrors("itemCode", "FILE_NOT_EXIST"));
            }
            return file;
        }
    }

    // ==================== 18. waive-attachment ====================

    @Component
    public static class WaiveAttachmentHandler extends AbstractActionHandler {
        private final AurumSaleFileMapper saleFileMapper;
        private final AttachmentRuleConfigMapper ruleConfigMapper;

        public WaiveAttachmentHandler(ActionSupport support,
                                      AurumSaleFileMapper saleFileMapper,
                                      AttachmentRuleConfigMapper ruleConfigMapper) {
            super(support);
            this.saleFileMapper = saleFileMapper;
            this.ruleConfigMapper = ruleConfigMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.WAIVE_ATTACHMENT;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            String itemCode = s.required(req, "itemCode");
            String reason = s.required(req, "reason");
            String approvalRef = s.required(req, "approvalRef");
            validateWaive(reason, approvalRef);

            AurumSaleFile file = saleFileMapper.selectOne(Wrappers.<AurumSaleFile>lambdaQuery()
                    .eq(AurumSaleFile::getProductId, p.getProductCode())
                    .eq(AurumSaleFile::getParamVersionId, p.getCurrentParamVersionId())
                    .eq(AurumSaleFile::getFileType, itemCode)
                    .last("limit 1"));
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            if (file == null) {
                file = new AurumSaleFile();
                file.setProductId(p.getProductCode());
                file.setParamVersionId(p.getCurrentParamVersionId());
                file.setFileType(itemCode);
                file.setRequiredFlag(requiredFlag(p, itemCode));
                file.setRuleSource("PRODUCT_TYPE");
                file.setVerifyStatus("WAIVED");
                file.setWaiveReason(reason);
                file.setApprovalInstanceId(approvalRef);
                file.setReviewer(s.userContext().getOperatorIdStr());
                file.setReviewTime(s.now());
                saleFileMapper.insert(file);
            } else {
                file.setVerifyStatus("WAIVED");
                file.setWaiveReason(reason);
                file.setApprovalInstanceId(approvalRef);
                file.setReviewer(s.userContext().getOperatorIdStr());
                file.setReviewTime(s.now());
                saleFileMapper.updateById(file);
            }

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.ATTACHMENT_WAIVED,
                    "附件豁免", itemCode);
            s.audit(action(), AuditOperationTypeEnum.FILE_WAIVE, p,
                    "附件豁免", itemCode, reason);

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }

        private String requiredFlag(AurumProduct p, String itemCode) {
            AttachmentRuleConfig rule = ruleConfigMapper.selectOne(
                    Wrappers.<AttachmentRuleConfig>lambdaQuery()
                            .eq(AttachmentRuleConfig::getProductType, s.stateQueryService().snapshotType(p))
                            .eq(AttachmentRuleConfig::getDocType, itemCode)
                            .eq(AttachmentRuleConfig::getStatus, "ENABLED")
                            .last("limit 1"));
            return rule == null ? "TRUE" : rule.getRequiredFlag();
        }
    }

    /** 豁免参数校验（纯函数，供单测）。 */
    public static void validateWaive(String reason, String approvalRef) {
        if (reason == null || reason.trim().length() < 10) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    Map.of("fieldErrors", List.of(Map.of("fieldCode", "reason", "code", "MIN_LENGTH_10"))));
        }
        if (approvalRef == null || approvalRef.isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    Map.of("fieldErrors", List.of(Map.of("fieldCode", "approvalRef", "code", "REQUIRED"))));
        }
    }
}
