package com.target.ufs.product.service.v2.action.handler;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.common.util.DictCompatMapper;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.change.AurumProductChange;
import com.target.ufs.product.entity.channel.AurumProductChannelPublish;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.mapper.change.AurumProductChangeMapper;
import com.target.ufs.product.mapper.channel.AurumProductChannelPublishMapper;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.param.AurumProductParamVersionMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.service.v2.action.AbstractActionHandler;
import com.target.ufs.product.service.v2.action.ActionRequest;
import com.target.ufs.product.service.v2.action.ActionResponse;
import com.target.ufs.product.service.v2.action.ActionSupport;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.support.LifecycleEventWriter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * T13：生命周期类 12 个动作 Handler（提交/上下架/渠道/变更/期次/终止）。
 *
 * <p>统一模式（其余 Handler 同此）：加载 → 乐观锁 → guard → 业务写 → CAS → 事件 → 审计 → 响应。
 * 重复的动作结构不再单独拆文件，按同样模式追加静态嵌套类即可。</p>
 */
public final class LifecycleActionHandlers {

    private LifecycleActionHandlers() {
    }

    private static final DateTimeFormatter CODE_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    // ==================== 1. submit-research-admission ====================

    // ==================== 1. submit-research-admission ====================

    @Component
    public static class SubmitResearchAdmissionHandler extends AbstractActionHandler {
        private final com.target.ufs.product.service.approval.ApprovalService approvalService;
        private final com.target.ufs.product.service.approval.ApprovalFlowService approvalFlowService;
        private final com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper approvalInstanceMapper;

        public SubmitResearchAdmissionHandler(ActionSupport support,
                                              com.target.ufs.product.service.approval.ApprovalService approvalService,
                                              com.target.ufs.product.service.approval.ApprovalFlowService approvalFlowService,
                                              com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper approvalInstanceMapper) {
            super(support);
            this.approvalService = approvalService;
            this.approvalFlowService = approvalFlowService;
            this.approvalInstanceMapper = approvalInstanceMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.SUBMIT_RESEARCH_ADMISSION;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);

            p.setLifecycleStage("RESEARCH_ADMISSION");
            p.setApprovalStatus("PENDING");
            p.setBlockingNode("研发准入审批");
            s.touch(p);

            com.target.ufs.product.entity.approval.AurumApprovalFlow flow =
                    approvalFlowService.findEnabledByBizType("PRODUCT");
            if (flow == null) {
                throw new com.target.ufs.common.core.exception.BizException(
                        ErrorCodeEnum.APPROVAL_FLOW_NOT_EXIST);
            }
            AurumApprovalInstance inst = null;
            if (p.getId() != null) {
                Long instanceId = approvalService.startApproval("PRODUCT", p.getId(),
                        p.getProductName(), flow.getId(), s.userContext().getOperatorId());
                inst = approvalInstanceMapper.selectById(instanceId);
                if (inst != null) {
                    p.setCurrentApprovalId(inst.getInstanceCode());
                }
            }

            s.cas(p);

            String eventId = s.event(p, from, LifecycleEventTypeEnum.SUBMIT_RESEARCH,
                    "提交研发准入", req.getReason());
            s.audit(action(), AuditOperationTypeEnum.SUBMIT, p, "提交研发准入",
                    null, inst == null ? "PENDING" : inst.getInstanceCode());

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            if (inst != null) {
                resp.setApprovalInstance(s.approvalRef(inst));
            }
            return resp;
        }
    }

    // ==================== 2. submit-pre-issuance ====================

    @Component
    public static class SubmitPreIssuanceHandler extends AbstractActionHandler {
        public SubmitPreIssuanceHandler(ActionSupport support) {
            super(support);
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.SUBMIT_PRE_ISSUANCE;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            String versionId = s.paramVersionId(req, p);
            if (versionId != null && !versionId.isBlank()) {
                p.setCurrentParamVersionId(versionId);
            }
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            AurumApprovalInstance inst = s.createApproval(p, "PRE_ISSUANCE", "发行前审批", req);
            p.setApprovalStatus("PENDING");
            p.setBlockingNode("发行前审批");
            p.setCurrentApprovalId(inst.getInstanceCode());
            s.touch(p);
            s.cas(p);

            String eventId = s.event(p, from, LifecycleEventTypeEnum.SUBMIT_PRE_ISSUANCE,
                    "提交发行前审批", req.getReason());
            s.audit(action(), AuditOperationTypeEnum.SUBMIT, p, "提交发行前审批", null, inst.getInstanceCode());

            ActionResponse resp = s.response(p);
            resp.setApprovalInstance(s.approvalRef(inst));
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 3. list ====================

    @Component
    public static class ListHandler extends AbstractActionHandler {
        private final AurumProductChannelPublishMapper channelMapper;

        public ListHandler(ActionSupport support, AurumProductChannelPublishMapper channelMapper) {
            super(support);
            this.channelMapper = channelMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.LIST;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            p.setLifecycleStage("ISSUED");
            p.setGlobalListingStatus("LISTED");
            p.setSalesStatus("ON_SALE");
            p.setBlockingNode("");
            s.touch(p);
            s.cas(p);

            for (String channelCode : s.list(req, "channels")) {
                upsert(p, channelCode);
            }

            String eventId = s.event(p, from, LifecycleEventTypeEnum.LIST, "上架", req.getReason());
            s.audit(action(), AuditOperationTypeEnum.ON_SHELF, p, "上架", null, "LISTED");
            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }

        private void upsert(AurumProduct p, String channelCode) {
            AurumProductChannelPublish row = channelMapper.selectOne(
                    Wrappers.<AurumProductChannelPublish>lambdaQuery()
                            .eq(AurumProductChannelPublish::getProductId, p.getProductCode())
                            .eq(AurumProductChannelPublish::getChannelCode, channelCode)
                            .last("limit 1"));
            if (row == null) {
                row = new AurumProductChannelPublish();
                row.setProductId(p.getProductCode());
                row.setChannelCode(channelCode);
                row.setPublishStatus("PUBLISHED");
                row.setPublishFlag("1");
                row.setPublishAt(s.now());
                row.setParamVersionId(p.getCurrentParamVersionId());
                channelMapper.insert(row);
            } else {
                row.setPublishStatus("PUBLISHED");
                row.setPublishFlag("1");
                row.setPublishAt(s.now());
                row.setParamVersionId(p.getCurrentParamVersionId());
                channelMapper.updateById(row);
            }
        }
    }

    // ==================== 4. delist ====================

    @Component
    public static class DelistHandler extends AbstractActionHandler {
        public DelistHandler(ActionSupport support) {
            super(support);
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.DELIST;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            p.setGlobalListingStatus("UNLISTED");
            p.setSalesStatus("NOT_ON_SALE");
            s.touch(p);
            s.cas(p);

            String eventId = s.event(p, from, LifecycleEventTypeEnum.DELIST, "下架",
                    s.required(req, "reason"));
            s.audit(action(), AuditOperationTypeEnum.OFF_SHELF, p, "下架", "LISTED", "UNLISTED");
            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 5. suspend ====================

    @Component
    public static class SuspendHandler extends AbstractActionHandler {
        public SuspendHandler(ActionSupport support) {
            super(support);
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.SUSPEND;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            p.setSalesStatus("SUSPENDED");
            s.touch(p);
            s.cas(p);

            String eventId = s.event(p, from, LifecycleEventTypeEnum.SUSPEND, "销售暂停",
                    s.required(req, "reason"));
            s.audit(action(), AuditOperationTypeEnum.SUSPEND, p, "销售暂停", "ON_SALE", "SUSPENDED");
            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 6. resume ====================

    @Component
    public static class ResumeHandler extends AbstractActionHandler {
        public ResumeHandler(ActionSupport support) {
            super(support);
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.RESUME;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            p.setSalesStatus("ON_SALE");
            s.touch(p);
            s.cas(p);

            String eventId = s.event(p, from, LifecycleEventTypeEnum.RESUME, "销售恢复", req.getReason());
            s.audit(action(), AuditOperationTypeEnum.RESUME, p, "销售恢复", "SUSPENDED", "ON_SALE");
            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 7. publish-channel ====================

    @Component
    public static class PublishChannelHandler extends AbstractActionHandler {
        private final AurumProductChannelPublishMapper channelMapper;

        public PublishChannelHandler(ActionSupport support, AurumProductChannelPublishMapper channelMapper) {
            super(support);
            this.channelMapper = channelMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.PUBLISH_CHANNEL;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            String channelCode = s.required(req, "channelCode");
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);

            AurumProductChannelPublish row = channelMapper.selectOne(
                    Wrappers.<AurumProductChannelPublish>lambdaQuery()
                            .eq(AurumProductChannelPublish::getProductId, p.getProductCode())
                            .eq(AurumProductChannelPublish::getChannelCode, channelCode)
                            .last("limit 1"));
            if (row == null) {
                row = new AurumProductChannelPublish();
                row.setProductId(p.getProductCode());
                row.setChannelCode(channelCode);
                row.setPublishStatus("PUBLISHED");
                row.setPublishFlag("1");
                row.setPublishAt(s.now());
                row.setParamVersionId(p.getCurrentParamVersionId());
                row.setEffectiveStart(s.str(req, "effectiveFrom"));
                row.setEffectiveEnd(s.str(req, "effectiveTo"));
                row.setDisplayTag(s.str(req, "displayTag"));
                channelMapper.insert(row);
            } else {
                row.setPublishStatus("PUBLISHED");
                row.setPublishFlag("1");
                row.setPublishAt(s.now());
                row.setParamVersionId(p.getCurrentParamVersionId());
                row.setEffectiveStart(s.str(req, "effectiveFrom"));
                row.setEffectiveEnd(s.str(req, "effectiveTo"));
                row.setDisplayTag(s.str(req, "displayTag"));
                channelMapper.updateById(row);
            }

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.PUBLISH_CHANNEL,
                    "渠道发布", channelCode);
            s.audit(action(), AuditOperationTypeEnum.CHANNEL_PUBLISH, p, "渠道发布", null, channelCode);

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 8. initiate-change ====================

    @Component
    public static class InitiateChangeHandler extends AbstractActionHandler {
        private final AurumProductParamVersionMapper paramVersionMapper;
        private final AurumProductChangeMapper changeMapper;

        public InitiateChangeHandler(ActionSupport support,
                                     AurumProductParamVersionMapper paramVersionMapper,
                                     AurumProductChangeMapper changeMapper) {
            super(support);
            this.paramVersionMapper = paramVersionMapper;
            this.changeMapper = changeMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.INITIATE_CHANGE;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            String baseVersionId = s.required(req, "baseVersionId");
            AurumProductParamVersion base = s.loadParamVersion(baseVersionId);
            if (base == null) {
                throw new V2BizException(ErrorCodeEnum.VERSION_NOT_EXIST);
            }
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);

            String changeCode = "CHG" + LocalDateTime.now().format(CODE_TS);
            AurumProductParamVersion nv = new AurumProductParamVersion();
            nv.setProductId(p.getProductCode());
            nv.setVersionNo(nextVersionNo(p.getProductCode()));
            nv.setVersionLabel("V" + nv.getVersionNo());
            nv.setSnapshotType("CHANGE");
            nv.setParamSnapshot(base.getParamSnapshot());
            nv.setReferenceChangeId(changeCode);
            nv.setParamVersionStatus("CONFIGURING");
            paramVersionMapper.insert(nv);

            AurumProductChange change = new AurumProductChange();
            change.setChangeCode(changeCode);
            change.setProductId(p.getProductCode());
            change.setProductName(p.getProductName());
            change.setProductCode(p.getProductCode());
            change.setChangeType("CHANGE");
            change.setChangeLevel(DictCompatMapper.normalizeUrgency(s.str(req, "changeLevel")));
            change.setChangeField(String.join(",", s.list(req, "changeScope")));
            change.setReason(req.getReason());
            change.setStatus("PENDING");
            change.setApplyStatus("PENDING");
            change.setNewParamVersionId(String.valueOf(nv.getId()));
            changeMapper.insert(change);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.CHANGE_INITIATE,
                    "发起变更", changeCode);
            s.audit(action(), AuditOperationTypeEnum.CHANGE_INITIATE, p, "发起变更", null, changeCode);

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }

        private int nextVersionNo(String productCode) {
            Long count = paramVersionMapper.selectCount(Wrappers.<AurumProductParamVersion>lambdaQuery()
                    .eq(AurumProductParamVersion::getProductId, productCode));
            return count == null ? 1 : count.intValue() + 1;
        }
    }

    // ==================== 9. initiate-correction ====================

    @Component
    public static class InitiateCorrectionHandler extends AbstractActionHandler {
        private final AurumProductChangeMapper changeMapper;

        public InitiateCorrectionHandler(ActionSupport support, AurumProductChangeMapper changeMapper) {
            super(support);
            this.changeMapper = changeMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.INITIATE_CORRECTION;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            String changeCode = "COR" + LocalDateTime.now().format(CODE_TS);

            AurumProductChange change = new AurumProductChange();
            change.setChangeCode(changeCode);
            change.setProductId(p.getProductCode());
            change.setProductName(p.getProductName());
            change.setProductCode(p.getProductCode());
            change.setChangeType("CORRECTION");
            change.setCorrectionType(s.str(req, "correctionType"));
            change.setReason(s.required(req, "reason"));
            change.setStatus("PENDING");
            change.setApplyStatus("PENDING");
            change.setChangedFieldsJson(writeJson(req.getParams() == null ? Map.of()
                    : req.getParams().getOrDefault("changes", Map.of())));
            changeMapper.insert(change);

            AurumApprovalInstance inst = s.createApproval(p, "PRE_ISSUANCE_CORRECTION", "发行前更正审批", req);
            p.setApprovalStatus("PENDING");
            p.setBlockingNode("更正审批");
            p.setCurrentApprovalId(inst.getInstanceCode());
            s.touch(p);
            s.cas(p);

            String eventId = s.event(p, from, LifecycleEventTypeEnum.CORRECTION_INITIATE,
                    "发起更正", changeCode);
            s.audit(action(), AuditOperationTypeEnum.CORRECTION_INITIATE, p, "发起更正", null, changeCode);

            ActionResponse resp = s.response(p);
            resp.setApprovalInstance(s.approvalRef(inst));
            resp.setEventId(eventId);
            return resp;
        }

        private String writeJson(Object value) {
            try {
                return s.objectMapper().writeValueAsString(value);
            } catch (JsonProcessingException e) {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2, s.fieldErrors("changes", "INVALID"));
            }
        }
    }

    // ==================== 10. issue-establish ====================

    @Component
    public static class IssueEstablishHandler extends AbstractActionHandler {
        private final AurumProductIssueMapper issueMapper;
        private final AurumProductQuotaMapper quotaMapper;

        public IssueEstablishHandler(ActionSupport support,
                                     AurumProductIssueMapper issueMapper,
                                     AurumProductQuotaMapper quotaMapper) {
            super(support);
            this.issueMapper = issueMapper;
            this.quotaMapper = quotaMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.ISSUE_ESTABLISH;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            AurumProductIssue issue = loadIssue(issueMapper, s.required(req, "issueId"));
            if (!"RAISING".equals(issue.getIssueLifecycleStatus())) {
                throw new V2BizException(ErrorCodeEnum.ACTION_STATE_NOT_ALLOWED,
                        Map.of("issueId", issue.getIssueCode(), "status", issue.getIssueLifecycleStatus()));
            }
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);

            BigDecimal amount = s.decimal(req, "amount");
            issue.setIssueLifecycleStatus("ESTABLISHED");
            issue.setEstablishedAt(s.str(req, "establishedAt") != null
                    ? s.str(req, "establishedAt") : s.now());
            if (amount != null) {
                issue.setIssueQuota(s.money(amount));
            }
            issueMapper.updateById(issue);
            upsertIssueQuota(p, issue);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.ISSUE_ESTABLISHED,
                    "期次成立", issue.getIssueCode());
            s.audit(action(), AuditOperationTypeEnum.ISSUE_ESTABLISH, p,
                    "期次成立", null, issue.getIssueCode());

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }

        private void upsertIssueQuota(AurumProduct p, AurumProductIssue issue) {
            AurumProductQuota quota = quotaMapper.selectOne(Wrappers.<AurumProductQuota>lambdaQuery()
                    .eq(AurumProductQuota::getProductId, p.getProductCode())
                    .eq(AurumProductQuota::getIssueId, issue.getIssueCode())
                    .last("limit 1"));
            String total = s.money(issue.getIssueQuota() != null ? issue.getIssueQuota() : issue.getIssueAmount());
            BigDecimal sold = s.num(issue.getSubscribedAmount());
            BigDecimal frozen = s.num(issue.getFrozenAmount());
            if (quota == null) {
                quota = new AurumProductQuota();
                quota.setProductId(p.getProductCode());
                quota.setIssueId(issue.getIssueCode());
                quota.setQuotaControl("TRUE");
                quota.setTotalAmount(total);
                quota.setSoldAmount(s.money(sold));
                quota.setFrozenAmount(s.money(frozen));
                quota.setAvailableAmount(s.money(new BigDecimal(total).subtract(sold).subtract(frozen)));
                quotaMapper.insert(quota);
            } else {
                quota.setTotalAmount(total);
                quota.setAvailableAmount(s.money(new BigDecimal(total).subtract(
                        s.num(quota.getSoldAmount())).subtract(s.num(quota.getFrozenAmount()))));
                quotaMapper.updateById(quota);
            }
        }
    }

    // ==================== 11. issue-fail ====================

    @Component
    public static class IssueFailHandler extends AbstractActionHandler {
        private final AurumProductIssueMapper issueMapper;

        public IssueFailHandler(ActionSupport support, AurumProductIssueMapper issueMapper) {
            super(support);
            this.issueMapper = issueMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.ISSUE_FAIL;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            AurumProductIssue issue = loadIssue(issueMapper, s.required(req, "issueId"));
            if (!"RAISING".equals(issue.getIssueLifecycleStatus())) {
                throw new V2BizException(ErrorCodeEnum.ACTION_STATE_NOT_ALLOWED,
                        Map.of("issueId", issue.getIssueCode(), "status", issue.getIssueLifecycleStatus()));
            }
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);

            issue.setIssueLifecycleStatus("FAILED");
            issue.setFailReason(s.required(req, "failReason"));
            issue.setFailedAt(s.now());
            issueMapper.updateById(issue);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.ISSUE_FAILED,
                    "期次未成立", issue.getIssueCode());
            s.audit(action(), AuditOperationTypeEnum.ISSUE_FAIL, p,
                    "期次未成立", null, issue.getIssueCode());

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 12. terminate ====================

    @Component
    public static class TerminateHandler extends AbstractActionHandler {
        private final AurumProductIssueMapper issueMapper;

        public TerminateHandler(ActionSupport support, AurumProductIssueMapper issueMapper) {
            super(support);
            this.issueMapper = issueMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.TERMINATE;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            String scope = s.required(req, "scope").toUpperCase();
            String targetId = s.required(req, "targetId");
            String reason = s.required(req, "reason");
            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);

            LifecycleEventTypeEnum eventType;
            if ("ISSUE".equals(scope)) {
                AurumProductIssue issue = loadIssue(issueMapper, targetId);
                issue.setIssueLifecycleStatus("TERMINATED");
                issue.setTerminatedAt(s.now());
                issue.setFailReason(reason);
                issueMapper.updateById(issue);
                eventType = LifecycleEventTypeEnum.TERMINATE_ISSUE;
            } else if ("PRODUCT".equals(scope)) {
                p.setLifecycleStage("TERMINATED");
                p.setGlobalListingStatus("UNLISTED");
                p.setSalesStatus("NOT_ON_SALE");
                p.setBlockingNode("");
                eventType = LifecycleEventTypeEnum.TERMINATE_PRODUCT;
            } else {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        s.fieldErrors("scope", "INVALID"));
            }

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, eventType, "终止", targetId);
            s.audit(action(), AuditOperationTypeEnum.TERMINATE, p, "终止", null, scope + ":" + targetId);

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 共用 ====================

    private static AurumProductIssue loadIssue(AurumProductIssueMapper mapper, String issueId) {
        AurumProductIssue issue = mapper.selectOne(Wrappers.<AurumProductIssue>lambdaQuery()
                .eq(AurumProductIssue::getIssueCode, issueId)
                .last("limit 1"));
        if (issue == null && issueId != null && issueId.matches("\\d+")) {
            issue = mapper.selectById(Long.valueOf(issueId));
        }
        if (issue == null) {
            throw new V2BizException(ErrorCodeEnum.ISSUE_NOT_EXIST);
        }
        return issue;
    }

    /** 供测试：动作→事件类型映射（避免测试里写死字符串）。 */
    public static Map<String, String> eventOf() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("submit-research-admission", LifecycleEventTypeEnum.SUBMIT_RESEARCH.getCode());
        m.put("submit-pre-issuance", LifecycleEventTypeEnum.SUBMIT_PRE_ISSUANCE.getCode());
        m.put("list", LifecycleEventTypeEnum.LIST.getCode());
        m.put("delist", LifecycleEventTypeEnum.DELIST.getCode());
        m.put("suspend", LifecycleEventTypeEnum.SUSPEND.getCode());
        m.put("resume", LifecycleEventTypeEnum.RESUME.getCode());
        m.put("issue-establish", LifecycleEventTypeEnum.ISSUE_ESTABLISHED.getCode());
        m.put("issue-fail", LifecycleEventTypeEnum.ISSUE_FAILED.getCode());
        m.put("terminate", LifecycleEventTypeEnum.TERMINATE_PRODUCT.getCode());
        return m;
    }

    /** 供测试：期次动作前置状态。 */
    public static String raisingRequired() {
        return "RAISING";
    }
}
