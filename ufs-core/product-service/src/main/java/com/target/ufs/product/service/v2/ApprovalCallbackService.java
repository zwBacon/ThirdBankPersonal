package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.dto.v2.request.ApprovalCallbackRequest;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.change.AurumProductChange;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper;
import com.target.ufs.product.mapper.change.AurumProductChangeMapper;
import com.target.ufs.product.mapper.param.AurumProductParamVersionMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.service.v2.support.AuditLogWriter;
import com.target.ufs.product.service.v2.support.LifecycleEventWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * T18：审批回调分发（契约 §2.15）。
 *
 * <p>审批真源 {@code aurum_approval_instance.status}；同 approvalNo+result 重复回调直接回放，
 * 不重复写生命周期事件。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalCallbackService {

    private static final Set<String> RESULTS = Set.of("APPROVED", "REJECTED", "WITHDRAWN", "CANCELLED");
    private static final Set<String> TERMINAL = Set.of("APPROVED", "REJECTED", "WITHDRAWN", "CANCELLED");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AurumApprovalInstanceMapper approvalMapper;
    private final AurumProductMapper productMapper;
    private final AurumProductParamVersionMapper paramVersionMapper;
    private final AurumProductChangeMapper changeMapper;
    private final AurumProductQuotaMapper quotaMapper;
    private final ProductStateQueryService stateQueryService;
    private final LifecycleEventWriter lifecycleEventWriter;
    private final AuditLogWriter auditLogWriter;
    private final ObjectMapper objectMapper;

    @Transactional
    public Map<String, Object> callback(ApprovalCallbackRequest req) {
        String approvalNo = require(req.getApprovalNo(), "approvalNo");
        String result = require(req.getResult(), "result").toUpperCase();
        if (!RESULTS.contains(result)) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    Map.of("fieldErrors", java.util.List.of(
                            Map.of("fieldCode", "result", "code", "INVALID"))));
        }

        AurumApprovalInstance instance = approvalMapper.selectOne(
                Wrappers.<AurumApprovalInstance>lambdaQuery()
                        .eq(AurumApprovalInstance::getInstanceCode, approvalNo)
                        .last("limit 1"));
        if (instance == null) {
            throw new V2BizException(ErrorCodeEnum.APPROVAL_INSTANCE_NOT_EXIST);
        }

        String productCode = instance.getProductId() != null && !instance.getProductId().isBlank()
                ? instance.getProductId() : instance.getBizId();
        AurumProduct product = stateQueryService.load(productCode);
        String approvalType = instance.getApprovalType() != null
                ? instance.getApprovalType() : instance.getBizType();

        if (TERMINAL.contains(instance.getStatus())) {
            /* 重复回调：只回放，不重复写事件 */
            return out(true, approvalNo, approvalType, result, product, null);
        }

        Transition transition = transitionOf(approvalType, result);
        if (transition == null) {
            throw new V2BizException(ErrorCodeEnum.APPROVAL_BIZ_TYPE_INVALID, approvalType);
        }

        LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(product);

        instance.setStatus(result);
        instance.setCompletedAt(req.getOperatedAt() != null ? req.getOperatedAt() : now());
        approvalMapper.updateById(instance);

        if (transition.stage() != null) {
            product.setLifecycleStage(transition.stage());
        }
        if (transition.listingStatus() != null) {
            product.setGlobalListingStatus(transition.listingStatus());
        }
        if (transition.salesStatus() != null) {
            product.setSalesStatus(transition.salesStatus());
        }
        product.setApprovalStatus(transition.approvalStatus() != null
                ? transition.approvalStatus() : result);
        product.setBlockingNode("");
        product.setLastOperatedAt(now());

        if ("APPROVED".equals(result)) {
            product.setLastApprovedApprovalId(approvalNo);
        }
        if (TERMINAL.contains(result)) {
            product.setCurrentApprovalId("");
        }

        applyParamTransition(product, transition);
        applySpecial(product, approvalType, result, approvalNo, instance);

        productMapper.updateById(product);

        String eventId = "EV" + System.currentTimeMillis();
        lifecycleEventWriter.write(product.getProductCode(), LifecycleEventTypeEnum.APPROVAL_CALLBACK,
                from, LifecycleEventWriter.Snapshot.of(product),
                approvalType + ":" + result, req.getOpinion(), true);
        auditLogWriter.success("approval-callback", AuditOperationTypeEnum.APPROVAL_CALLBACK.name(),
                product, "审批回调 " + approvalType, instance.getStatus(), result);

        return out(false, approvalNo, approvalType, result, product, eventId);
    }

    // ==================== 分发表 ====================

    /**
     * @param stage          目标生命周期阶段（null=不变）
     * @param approvalStatus 目标审批状态（null=用回调 result）
     * @param paramFrom      参数版本原状态（null=不变）
     * @param paramTo        参数版本目标状态
     * @param listingStatus  目标上架状态
     * @param salesStatus    目标销售状态
     */
    public record Transition(String stage, String approvalStatus,
                             String paramFrom, String paramTo,
                             String listingStatus, String salesStatus) {
    }

    public static Transition transitionOf(String approvalType, String result) {
        String type = approvalType == null ? "" : approvalType;
        boolean approved = "APPROVED".equals(result);
        boolean rejected = "REJECTED".equals(result);
        return switch (type) {
            case "RESEARCH_ADMISSION" -> approved
                    ? new Transition("ISSUANCE_PREP", "APPROVED", null, null, null, null)
                    : rejected
                    ? new Transition("RESEARCH_ADMISSION", "REJECTED", null, null, null, null)
                    : new Transition("DRAFT", null, null, null, null, null);
            case "PRE_ISSUANCE" -> approved
                    ? new Transition("ISSUED", "APPROVED", "LOCKED", "PUBLISHED",
                    "NOT_LISTED", "NOT_ON_SALE")
                    : rejected
                    ? new Transition("ISSUANCE_PREP", "REJECTED", "LOCKED", "COMPLETED", null, null)
                    : new Transition("ISSUANCE_PREP", null, "LOCKED", "COMPLETED", null, null);
            case "PRE_ISSUANCE_CORRECTION" -> approved
                    ? new Transition(null, "APPROVED", "LOCKED", "COMPLETED", null, null)
                    : rejected
                    ? new Transition(null, "REJECTED", null, null, null, null)
                    : new Transition(null, null, null, null, null, null);
            case "CHANGE" -> approved
                    ? new Transition(null, "APPROVED", null, null, "UNLISTED", null)
                    : rejected
                    ? new Transition(null, "REJECTED", null, null, "UNLISTED", null)
                    : new Transition(null, null, null, null, "UNLISTED", null);
            default -> null;
        };
    }

    // ==================== 内部 ====================

    private void applyParamTransition(AurumProduct product, Transition transition) {
        if (transition.paramFrom() == null || transition.paramTo() == null) {
            return;
        }
        AurumProductParamVersion version = stateQueryService.loadParamVersion(product.getCurrentParamVersionId());
        if (version == null || !transition.paramFrom().equals(version.getParamVersionStatus())) {
            return;
        }
        version.setParamVersionStatus(transition.paramTo());
        if ("PUBLISHED".equals(transition.paramTo())) {
            version.setPublishedFlag("1");
            version.setPublishedAt(now());
        }
        paramVersionMapper.updateById(version);
    }

    private void applySpecial(AurumProduct product, String approvalType, String result,
                              String approvalNo, AurumApprovalInstance instance) {
        if ("PRE_ISSUANCE".equals(approvalType) && "APPROVED".equals(result)) {
            upsertProductQuota(product);
        }
        if ("CHANGE".equals(approvalType)) {
            applyChange(product, result, approvalNo);
        }
        if ("PRE_ISSUANCE_CORRECTION".equals(approvalType) && "APPROVED".equals(result)) {
            applyCorrection(product);
        }
        if (instance.getApprovalType() == null) {
            instance.setApprovalType(approvalType);
        }
    }

    private void upsertProductQuota(AurumProduct product) {
        AurumProductQuota quota = quotaMapper.selectOne(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, product.getProductCode())
                .isNull(AurumProductQuota::getIssueId)
                .last("limit 1"));
        BigDecimal total = product.getPlannedIssueScale() == null || product.getPlannedIssueScale().isBlank()
                ? BigDecimal.ZERO : new BigDecimal(product.getPlannedIssueScale());
        String totalText = total.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        if (quota == null) {
            quota = new AurumProductQuota();
            quota.setProductId(product.getProductCode());
            quota.setQuotaControl("TRUE");
            quota.setTotalAmount(totalText);
            quota.setSoldAmount("0.00");
            quota.setFrozenAmount("0.00");
            quota.setAvailableAmount(totalText);
            quotaMapper.insert(quota);
        } else {
            quota.setTotalAmount(totalText);
            quota.setAvailableAmount(totalText);
            quotaMapper.updateById(quota);
        }
    }

    private void applyChange(AurumProduct product, String result, String approvalNo) {
        AurumProductChange change = changeMapper.selectOne(Wrappers.<AurumProductChange>lambdaQuery()
                .eq(AurumProductChange::getProductId, product.getProductCode())
                .eq(AurumProductChange::getChangeType, "CHANGE")
                .orderByDesc(AurumProductChange::getId)
                .last("limit 1"));
        if (change == null) {
            return;
        }
        change.setStatus("APPROVED".equals(result) ? "APPROVED"
                : "REJECTED".equals(result) ? "REJECTED" : "WITHDRAWN");
        change.setApplyStatus(change.getStatus());
        change.setApprovalInstanceId(approvalNo);
        changeMapper.updateById(change);

        if (!"APPROVED".equals(result) || change.getNewParamVersionId() == null) {
            return;
        }
        AurumProductParamVersion newVersion = stateQueryService.loadParamVersion(change.getNewParamVersionId());
        if (newVersion == null) {
            return;
        }
        AurumProductParamVersion oldVersion = stateQueryService.loadParamVersion(product.getCurrentParamVersionId());
        if (oldVersion != null && !String.valueOf(oldVersion.getId()).equals(String.valueOf(newVersion.getId()))) {
            oldVersion.setParamVersionStatus("ARCHIVED");
            oldVersion.setArchivedAt(now());
            paramVersionMapper.updateById(oldVersion);
        }
        newVersion.setParamVersionStatus("PUBLISHED");
        newVersion.setPublishedFlag("1");
        newVersion.setPublishedAt(now());
        paramVersionMapper.updateById(newVersion);
        product.setCurrentParamVersionId(String.valueOf(newVersion.getId()));
        product.setGlobalListingStatus("UNLISTED");
    }

    private void applyCorrection(AurumProduct product) {
        AurumProductChange change = changeMapper.selectOne(Wrappers.<AurumProductChange>lambdaQuery()
                .eq(AurumProductChange::getProductId, product.getProductCode())
                .eq(AurumProductChange::getChangeType, "CORRECTION")
                .orderByDesc(AurumProductChange::getId)
                .last("limit 1"));
        if (change == null) {
            return;
        }
        change.setStatus("APPROVED");
        change.setApplyStatus("APPLIED");
        changeMapper.updateById(change);

        if (change.getChangedFieldsJson() == null || change.getChangedFieldsJson().isBlank()) {
            return;
        }
        try {
            JsonNode node = objectMapper.readTree(change.getChangedFieldsJson());
            if (node.hasNonNull("productName")) {
                product.setProductName(node.get("productName").asText());
            }
            if (node.hasNonNull("productShortName")) {
                product.setProductShortName(node.get("productShortName").asText());
            }
            if (node.hasNonNull("productCategory")) {
                product.setProductCategory(node.get("productCategory").asText());
            }
        } catch (Exception e) {
            log.warn("更正字段 JSON 解析失败 changeCode={}", change.getChangeCode(), e);
        }
    }

    private Map<String, Object> out(boolean replayed, String approvalNo, String approvalType,
                                    String result, AurumProduct product, String eventId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("replayed", replayed);
        out.put("approvalNo", approvalNo);
        out.put("approvalType", approvalType);
        out.put("result", result);
        out.put("productId", product.getProductCode());
        out.put("version", product.getVersion());
        out.put("eventId", eventId);
        return out;
    }

    private String require(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    Map.of("fieldErrors", java.util.List.of(
                            Map.of("fieldCode", field, "code", "REQUIRED"))));
        }
        return value;
    }

    private String now() {
        return LocalDateTime.now().format(TS);
    }
}
