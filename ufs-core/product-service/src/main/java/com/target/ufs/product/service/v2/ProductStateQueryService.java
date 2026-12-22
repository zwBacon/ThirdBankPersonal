package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleStageEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.common.util.DictCompatMapper;
import com.target.ufs.product.dto.v2.response.ProductStateLite;
import com.target.ufs.product.dto.v2.response.ProductStateResp;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.channel.AurumProductChannelPublish;
import com.target.ufs.product.entity.config.AttachmentRuleConfig;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.entity.quota.AurumProductQuotaFreezeRecord;
import com.target.ufs.product.entity.sale.AurumSaleFile;
import com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper;
import com.target.ufs.product.mapper.channel.AurumProductChannelPublishMapper;
import com.target.ufs.product.mapper.change.AurumProductChangeMapper;
import com.target.ufs.product.mapper.config.AttachmentRuleConfigMapper;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.param.AurumProductParamVersionMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaFreezeRecordMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.mapper.sale.AurumSaleFileMapper;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.guard.GuardEvaluator;
import com.target.ufs.product.service.v2.guard.GuardRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 六组状态聚合（契约 §2.3）。
 *
 * <p>只读；同时为 T06～T11 提供 {@link #buildContext} 与 {@link #toLite}，保证口径唯一。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductStateQueryService {

    private static final String SUSPENDED = "SUSPENDED";
    private static final String LISTED = "LISTED";
    private static final String ON_SALE = "ON_SALE";
    private static final Set<String> DISPLAYABLE = Set.of("RAISING", "ESTABLISHED", "IN_FORCE");
    private static final Set<String> ACTIVE_CHANGE = Set.of("DRAFT", "PENDING", "APPROVING");

    private final AurumProductMapper productMapper;
    private final AurumApprovalInstanceMapper approvalInstanceMapper;
    private final AurumProductParamVersionMapper paramVersionMapper;
    private final AurumProductChannelPublishMapper channelPublishMapper;
    private final AurumProductIssueMapper issueMapper;
    private final AurumProductQuotaMapper quotaMapper;
    private final AurumProductQuotaFreezeRecordMapper freezeRecordMapper;
    private final AurumSaleFileMapper saleFileMapper;
    private final AurumProductChangeMapper changeMapper;
    private final AttachmentRuleConfigMapper attachmentRuleConfigMapper;
    private final GuardEvaluator guardEvaluator;

    @Transactional(readOnly = true)
    public ProductStateResp get(String productId, boolean withIssue, boolean withChannel, boolean withQuota) {
        AurumProduct p = load(productId);
        ProductStateResp resp = new ProductStateResp();
        resp.setProductId(p.getProductCode());
        resp.setProductCode(p.getProductCode());
        resp.setProductName(p.getProductName());
        resp.setProductTypeSnapshot(snapshotType(p));
        resp.setBusinessLine(p.getProductCategory());
        resp.setCatalogNodeId(p.getProductCatalogId());
        resp.setVersion(p.getVersion());
        resp.setLifecycleStage(p.getLifecycleStage());
        resp.setSalesStatus(p.getSalesStatus());
        resp.setGlobalListingStatus(p.getGlobalListingStatus());
        resp.setSuspendFlag(SUSPENDED.equals(p.getSalesStatus()));
        resp.setUpdatedAt(p.getUpdatedAt());

        resp.setCurrentApproval(approvalRef(p.getCurrentApprovalId()));
        resp.setLastApprovedApproval(approvalRef(p.getLastApprovedApprovalId()));
        resp.setCurrentParamVersion(paramRef(p.getCurrentParamVersionId()));

        AurumProductParamVersion currentVersion = loadParamVersion(p.getCurrentParamVersionId());
        List<AurumSaleFile> files = loadSaleFiles(p, currentVersion);
        resp.setAttachmentSummary(attachmentSummary(p, files));

        if (withChannel) {
            resp.setChannelPublishSummary(channelSummary(p.getProductCode()));
        }
        if (withIssue) {
            List<AurumProductIssue> issues = loadIssues(p.getProductCode());
            resp.setIssueSummary(issueSummary(issues));
        }
        if (withQuota) {
            resp.setQuotaSummary(quotaSummary(p.getProductCode()));
        }

        GuardContext ctx = buildContext(p);
        resp.setAllowedActions(allowedActions(ctx));
        resp.setBlockingReasons(blockingReasons(ctx));
        resp.setActionsVersion(p.getVersion());
        return resp;
    }

    /** 六组状态上下文：供动作接口与只读接口共用。 */
    public GuardContext buildContext(AurumProduct p) {
        String productCode = p.getProductCode();
        AurumProductParamVersion version = loadParamVersion(p.getCurrentParamVersionId());
        List<AurumProductIssue> issues = loadIssues(productCode);
        long displayable = issues.stream()
                .filter(i -> DISPLAYABLE.contains(i.getIssueLifecycleStatus())).count();
        long raising = issues.stream()
                .filter(i -> "RAISING".equals(i.getIssueLifecycleStatus())).count();

        AurumProductQuota quota = loadProductQuota(productCode);
        boolean quotaControl = quota == null ? true : isTrue(quota.getQuotaControl());
        boolean quotaConfigured = quota != null;

        boolean approvalPending = false;
        if (p.getCurrentApprovalId() != null) {
            AurumApprovalInstance inst = approvalByCode(p.getCurrentApprovalId());
            approvalPending = inst != null && "PENDING".equals(inst.getStatus());
        }

        return GuardContext.builder()
            .product(p)
            .currentParamVersion(version)
            .issues(issues)
            .approvalPending(approvalPending)
            .paramPublished(version != null && "PUBLISHED".equals(version.getParamVersionStatus()))
            .fileComplete(fileComplete(p, version))
            .quotaControl(quotaControl)
            .quotaConfigured(quotaConfigured)
            .quotaAvailable(quota == null ? null
                : new BigDecimal(quota.getAvailableAmount() == null ? "0" : quota.getAvailableAmount()))
            .channelQuotaConfigured(true)
            .displayableIssueCount(displayable)
            .raisingIssueCount(raising)
            .issueQuotaExceeded(false)
            .activeChangeOrCorrection(activeChange(productCode))
            .unsettledQuota(unsettledQuota(productCode))
            .catalogMapped(p.getProductCatalogId() != null && !p.getProductCatalogId().isBlank())
            .identityFieldTouched(false).build();
    }

    public ProductStateLite toLite(AurumProduct p) {
        ProductStateLite lite = new ProductStateLite();
        lite.setProductId(p.getProductCode());
        lite.setProductCode(p.getProductCode());
        lite.setVersion(p.getVersion());
        lite.setLifecycleStage(p.getLifecycleStage());
        lite.setSalesStatus(p.getSalesStatus());
        lite.setGlobalListingStatus(p.getGlobalListingStatus());
        lite.setCurrentApproval(approvalRef(p.getCurrentApprovalId()));
        lite.setCurrentParamVersion(paramRef(p.getCurrentParamVersionId()));
        return lite;
    }

    /** 轻量状态 + 可选子结构（契约 §2.12 state-batch 复用同一实现）。 */
    public ProductStateLite toLite(AurumProduct p, boolean withIssue, boolean withChannel) {
        ProductStateLite lite = toLite(p);
        if (withChannel) {
            lite.setChannelPublishSummary(channelSummary(p.getProductCode()));
        }
        if (withIssue) {
            lite.setIssueSummary(issueSummary(loadIssues(p.getProductCode())));
        }
        return lite;
    }

    public AurumProduct load(String productId) {
        AurumProduct p = productMapper.selectOne(Wrappers.<AurumProduct>lambdaQuery()
                .eq(AurumProduct::getProductCode, productId)
                .last("limit 1"));
        if (p == null && productId != null && productId.matches("\\d+")) {
            p = productMapper.selectById(Long.valueOf(productId));
        }
        if (p == null) {
            throw new V2BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }
        p.setLifecycleStage(DictCompatMapper.stageToNew(p.getLifecycleStage()));
        return p;
    }

    // ==================== guard 输出 ====================

    private List<ProductStateResp.AllowedAction> allowedActions(GuardContext ctx) {
        List<ProductStateResp.AllowedAction> list = new ArrayList<>();
        for (ProductActionCodeEnum action : ProductActionCodeEnum.values()) {
            List<GuardRule.Violation> violations = guardEvaluator.evaluate(action, ctx);
            ProductStateResp.AllowedAction a = new ProductStateResp.AllowedAction();
            a.setCode(action.getCode());
            a.setLabel(action.getLabel());
            a.setEnabled(violations.isEmpty());
            a.setReasonCode(violations.isEmpty() ? null : violations.get(0).code());
            list.add(a);
        }
        return list;
    }

    /**
     * 只汇总“阶段已满足、被其它 guard 阻断”的原因，避免把不相关动作的 guard 噪音带出来。
     */
    private List<ProductStateResp.BlockingReason> blockingReasons(GuardContext ctx) {
        Map<String, ProductStateResp.BlockingReason> dedup = new LinkedHashMap<>();
        for (ProductActionCodeEnum action : ProductActionCodeEnum.values()) {
            List<GuardRule.Violation> violations = guardEvaluator.evaluate(action, ctx);
            boolean stageOk = ctx.isStageAllowed();
            if (!stageOk) {
                continue;
            }
            for (GuardRule.Violation v : violations) {
                dedup.putIfAbsent(v.code() + "|" + v.field(), toReason(v));
            }
        }
        return new ArrayList<>(dedup.values());
    }

    private ProductStateResp.BlockingReason toReason(GuardRule.Violation v) {
        ProductStateResp.BlockingReason r = new ProductStateResp.BlockingReason();
        r.setCode(v.code());
        r.setField(v.field());
        r.setMessage(v.message());
        return r;
    }

    // ==================== 数据加载 ====================

    private AurumApprovalInstance approvalByCode(String instanceCode) {
        if (instanceCode == null || instanceCode.isBlank()) {
            return null;
        }
        return approvalInstanceMapper.selectOne(Wrappers.<AurumApprovalInstance>lambdaQuery()
                .eq(AurumApprovalInstance::getInstanceCode, instanceCode)
                .last("limit 1"));
    }

    private ProductStateResp.ApprovalRef approvalRef(String instanceCode) {
        AurumApprovalInstance inst = approvalByCode(instanceCode);
        if (inst == null) {
            return null;
        }
        ProductStateResp.ApprovalRef ref = new ProductStateResp.ApprovalRef();
        ref.setType(inst.getApprovalType());
        ref.setStatus(inst.getStatus());
        ref.setInstanceId(inst.getInstanceCode());
        ref.setSubmittedAt(inst.getSubmittedAt());
        ref.setCompletedAt(inst.getCompletedAt());
        return ref;
    }

    public AurumProductParamVersion loadParamVersion(String versionId) {
        if (versionId == null || versionId.isBlank()) {
            return null;
        }
        return paramVersionMapper.selectById(versionId);
    }

    private ProductStateResp.ParamVersionRef paramRef(String versionId) {
        AurumProductParamVersion v = loadParamVersion(versionId);
        if (v == null) {
            return null;
        }
        ProductStateResp.ParamVersionRef ref = new ProductStateResp.ParamVersionRef();
        ref.setNo(v.getVersionNo());
        ref.setStatus(v.getParamVersionStatus());
        ref.setVersionId(String.valueOf(v.getId()));
        ref.setPublishedAt(v.getPublishedAt());
        return ref;
    }

    private List<AurumSaleFile> loadSaleFiles(AurumProduct p, AurumProductParamVersion version) {
        if (version == null) {
            return List.of();
        }
        return saleFileMapper.selectList(Wrappers.<AurumSaleFile>lambdaQuery()
                .eq(AurumSaleFile::getProductId, p.getProductCode())
                .eq(AurumSaleFile::getParamVersionId, String.valueOf(version.getId())));
    }

    private List<AurumProductIssue> loadIssues(String productCode) {
        return issueMapper.selectList(Wrappers.<AurumProductIssue>lambdaQuery()
                .eq(AurumProductIssue::getProductId, productCode)
                .orderByDesc(AurumProductIssue::getIssueSeq));
    }

    private AurumProductQuota loadProductQuota(String productCode) {
        return quotaMapper.selectOne(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, productCode)
                .isNull(AurumProductQuota::getIssueId)
                .last("limit 1"));
    }

    private ProductStateResp.ChannelSummary channelSummary(String productCode) {
        List<AurumProductChannelPublish> rows = channelPublishMapper.selectList(
                Wrappers.<AurumProductChannelPublish>lambdaQuery()
                        .eq(AurumProductChannelPublish::getProductId, productCode));
        ProductStateResp.ChannelSummary s = new ProductStateResp.ChannelSummary();
        s.setTotal(rows.size());
        for (AurumProductChannelPublish row : rows) {
            String st = row.getPublishStatus();
            if ("PUBLISHED".equals(st)) {
                s.setPublished(s.getPublished() + 1);
            } else if ("OFFLINE".equals(st)) {
                s.setOffline(s.getOffline() + 1);
            } else {
                s.setNotPublished(s.getNotPublished() + 1);
            }
        }
        return s;
    }

    private ProductStateResp.IssueSummary issueSummary(List<AurumProductIssue> issues) {
        ProductStateResp.IssueSummary s = new ProductStateResp.IssueSummary();
        s.setTotal(issues.size());
        for (AurumProductIssue i : issues) {
            switch (i.getIssueLifecycleStatus() == null ? "" : i.getIssueLifecycleStatus()) {
                case "RAISING" -> s.setRaising(s.getRaising() + 1);
                case "ESTABLISHED" -> s.setEstablished(s.getEstablished() + 1);
                case "IN_FORCE" -> s.setInForce(s.getInForce() + 1);
                case "FAILED" -> s.setFailed(s.getFailed() + 1);
                case "TERMINATED" -> s.setTerminated(s.getTerminated() + 1);
                default -> { }
            }
        }
        return s;
    }

    private ProductStateResp.QuotaSummary quotaSummary(String productCode) {
        AurumProductQuota q = loadProductQuota(productCode);
        ProductStateResp.QuotaSummary s = new ProductStateResp.QuotaSummary();
        boolean control = q == null || isTrue(q.getQuotaControl());
        s.setControl(control);
        s.setUnit("元");
        if (q == null || !control) {
            s.setTotalAmount("0.00");
            s.setAvailableAmount("0.00");
        } else {
            s.setTotalAmount(money(q.getTotalAmount()));
            s.setAvailableAmount(money(q.getAvailableAmount()));
        }
        return s;
    }

    private ProductStateResp.AttachmentSummary attachmentSummary(AurumProduct p, List<AurumSaleFile> files) {
        ProductStateResp.AttachmentSummary s = new ProductStateResp.AttachmentSummary();
        int requiredCount = requiredDocCount(p);
        s.setTotal(requiredCount > 0 ? requiredCount : files.size());
        for (AurumSaleFile f : files) {
            switch (f.getVerifyStatus() == null ? "PENDING" : f.getVerifyStatus()) {
                case "PASSED" -> s.setPassed(s.getPassed() + 1);
                case "FAILED" -> s.setFailed(s.getFailed() + 1);
                case "WAIVED" -> s.setWaived(s.getWaived() + 1);
                default -> s.setPending(s.getPending() + 1);
            }
        }
        if (files.isEmpty()) {
            s.setStatus("NOT_STARTED");
        } else if (s.getFailed() > 0) {
            s.setStatus("FAILED");
        } else if (s.getPassed() + s.getWaived() >= s.getTotal() && s.getTotal() > 0) {
            s.setStatus(s.getPassed() > 0 ? "PASSED" : "WAIVED");
        } else {
            s.setStatus("PARTIAL");
        }
        return s;
    }

    private boolean fileComplete(AurumProduct p, AurumProductParamVersion version) {
        if (version == null) {
            return false;
        }
        List<AttachmentRuleConfig> rules = attachmentRuleConfigMapper.selectList(
                Wrappers.<AttachmentRuleConfig>lambdaQuery()
                        .eq(AttachmentRuleConfig::getProductType, snapshotType(p))
                        .eq(AttachmentRuleConfig::getStatus, "ENABLED"));
        if (rules.isEmpty()) {
            return true;
        }
        Map<String, AurumSaleFile> byType = new LinkedHashMap<>();
        for (AurumSaleFile f : loadSaleFiles(p, version)) {
            byType.put(f.getFileType(), f);
        }
        for (AttachmentRuleConfig rule : rules) {
            if (!isTrue(rule.getRequiredFlag())) {
                continue;
            }
            AurumSaleFile f = byType.get(rule.getDocType());
            if (f == null) {
                return false;
            }
            if (!"PASSED".equals(f.getVerifyStatus()) && !"WAIVED".equals(f.getVerifyStatus())) {
                return false;
            }
        }
        return true;
    }

    private boolean activeChange(String productCode) {
        Long n = changeMapper.selectCount(Wrappers.<com.target.ufs.product.entity.change.AurumProductChange>lambdaQuery()
                .eq(com.target.ufs.product.entity.change.AurumProductChange::getProductId, productCode)
                .in(com.target.ufs.product.entity.change.AurumProductChange::getStatus, ACTIVE_CHANGE));
        return n != null && n > 0;
    }

    private boolean unsettledQuota(String productCode) {
        List<AurumProductQuota> quotas = quotaMapper.selectList(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, productCode));
        if (quotas.isEmpty()) {
            return false;
        }
        List<String> ids = quotas.stream().map(q -> String.valueOf(q.getId())).toList();
        Long n = freezeRecordMapper.selectCount(Wrappers.<AurumProductQuotaFreezeRecord>lambdaQuery()
                .in(AurumProductQuotaFreezeRecord::getQuotaId, ids)
                .ne(AurumProductQuotaFreezeRecord::getStatus, "CLOSED"));
        return n != null && n > 0;
    }

    private int requiredDocCount(AurumProduct p) {
        Long n = attachmentRuleConfigMapper.selectCount(Wrappers.<AttachmentRuleConfig>lambdaQuery()
                .eq(AttachmentRuleConfig::getProductType, snapshotType(p))
                .eq(AttachmentRuleConfig::getStatus, "ENABLED")
                .eq(AttachmentRuleConfig::getRequiredFlag, "TRUE"));
        return n == null ? 0 : n.intValue();
    }

    public String snapshotType(AurumProduct p) {
        return p.getProductTypeSnapshot() != null && !p.getProductTypeSnapshot().isBlank()
                ? p.getProductTypeSnapshot() : p.getProductType();
    }

    public static boolean isTrue(String v) {
        if (v == null) {
            return false;
        }
        return switch (v.trim().toUpperCase()) {
            case "TRUE", "1", "Y", "YES" -> true;
            default -> false;
        };
    }

    private String money(String v) {
        return v == null ? "0.00" : new BigDecimal(v).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    /** 供 T06 复用：新旧码归一。 */
    public static String normalizeStage(String stage) {
        return DictCompatMapper.stageToNew(stage);
    }

    /** 供 T06/T11 复用：是否可展示期次。 */
    public static boolean isDisplayable(String issueLifecycleStatus) {
        return DISPLAYABLE.contains(issueLifecycleStatus);
    }

    /** 供 T02 单测断言。 */
    public static Set<String> displayableStatuses() {
        return DISPLAYABLE;
    }

    /** 供 T02 单测断言。 */
    public static String stageEnumCheck() {
        return LifecycleStageEnum.RESEARCH_ADMISSION.getCode();
    }
}
