package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.dto.v2.response.ApprovalContextResp;
import com.target.ufs.product.dto.v2.response.IssueListResp;
import com.target.ufs.product.dto.v2.response.ProductStateResp;
import com.target.ufs.product.dto.v2.response.SaleFileListResp;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.approval.AurumApprovalTask;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper;
import com.target.ufs.product.mapper.approval.AurumApprovalTaskMapper;
import com.target.ufs.product.mapper.param.AurumProductParamVersionMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * T09：审批聚合上下文（契约 §2.10）。
 *
 * <p>审批真源 {@code aurum_approval_instance.status}；本接口只聚合展示，不驱动状态。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalContextService {

    private final AurumApprovalInstanceMapper instanceMapper;
    private final AurumApprovalTaskMapper taskMapper;
    private final AurumProductParamVersionMapper paramVersionMapper;
    private final AurumProductQuotaMapper quotaMapper;
    private final ProductStateQueryService stateQueryService;
    private final SaleFileQueryService saleFileQueryService;
    private final ProductIssueQueryService issueQueryService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public ApprovalContextResp get(String instanceId) {
        AurumApprovalInstance instance = load(instanceId);
        List<AurumApprovalTask> tasks = taskMapper.selectList(Wrappers.<AurumApprovalTask>lambdaQuery()
                .eq(AurumApprovalTask::getInstanceId, instance.getInstanceCode())
                .orderByAsc(AurumApprovalTask::getNodeOrder)
                .orderByAsc(AurumApprovalTask::getId));

        ApprovalContextResp resp = new ApprovalContextResp();
        resp.setInstance(toInstance(instance, tasks));
        resp.setTasks(toTasks(tasks));
        resp.setOpinionChain(toOpinions(tasks));

        String productId = instance.getProductId();
        if (productId != null && !productId.isBlank()) {
            fillProductPart(resp, productId, instance);
        } else {
            resp.setProductState(Map.of());
        }
        return resp;
    }

    // ==================== 组装 ====================

    private ApprovalContextResp.Instance toInstance(AurumApprovalInstance instance,
                                                    List<AurumApprovalTask> tasks) {
        ApprovalContextResp.Instance out = new ApprovalContextResp.Instance();
        out.setInstanceId(instance.getInstanceCode());
        out.setInstanceCode(instance.getInstanceCode());
        out.setApprovalType(instance.getApprovalType());
        out.setStatus(instance.getStatus());
        out.setSubmittedAt(instance.getSubmittedAt());

        AurumApprovalTask pending = tasks.stream()
                .filter(t -> "PENDING".equals(t.getTaskStatus()))
                .findFirst().orElse(null);
        if (pending != null) {
            ApprovalContextResp.Node node = new ApprovalContextResp.Node();
            node.setCode(pending.getNodeCode());
            node.setName(pending.getNodeName());
            out.setCurrentNode(node);
        }
        ApprovalContextResp.Submitter submitter = new ApprovalContextResp.Submitter();
        submitter.setId(instance.getSubmitterId());
        submitter.setName(instance.getSubmitterName());
        out.setSubmitter(submitter);
        return out;
    }

    private List<ApprovalContextResp.Task> toTasks(List<AurumApprovalTask> tasks) {
        List<ApprovalContextResp.Task> list = new ArrayList<>();
        for (AurumApprovalTask t : tasks) {
            ApprovalContextResp.Task out = new ApprovalContextResp.Task();
            out.setTaskId(t.getId() == null ? null : String.valueOf(t.getId()));
            out.setNodeName(t.getNodeName());
            out.setAssignee(t.getApproverId());
            out.setStatus(t.getTaskStatus());
            if ("PENDING".equals(t.getTaskStatus())) {
                out.setAllowedActions(List.of(action("APPROVE"), action("REJECT"), action("TRANSFER")));
            } else {
                out.setAllowedActions(List.of());
            }
            list.add(out);
        }
        return list;
    }

    private ApprovalContextResp.Action action(String code) {
        ApprovalContextResp.Action a = new ApprovalContextResp.Action();
        a.setCode(code);
        return a;
    }

    private List<ApprovalContextResp.Opinion> toOpinions(List<AurumApprovalTask> tasks) {
        List<AurumApprovalTask> handled = tasks.stream()
                .filter(t -> "APPROVED".equals(t.getTaskStatus()) || "REJECTED".equals(t.getTaskStatus()))
                .sorted(Comparator.comparing(t -> t.getNodeOrder() == null ? "" : t.getNodeOrder()))
                .toList();
        List<ApprovalContextResp.Opinion> list = new ArrayList<>();
        for (AurumApprovalTask t : handled) {
            ApprovalContextResp.Opinion out = new ApprovalContextResp.Opinion();
            out.setNode(t.getNodeCode());
            out.setApprover(t.getApproverId());
            out.setResult(t.getTaskStatus());
            out.setComment(t.getCommentText());
            out.setAt(t.getHandledAt());
            list.add(out);
        }
        return list;
    }

    private void fillProductPart(ApprovalContextResp resp, String productId,
                                 AurumApprovalInstance instance) {
        AurumProduct product;
        try {
            product = stateQueryService.load(productId);
        } catch (V2BizException e) {
            resp.setProductState(Map.of());
            return;
        }
        ProductStateResp state = stateQueryService.get(productId, false, false, false);
        resp.setProductState(state);

        AurumProductParamVersion version = paramVersion(instance, product);
        resp.setParamVersion(paramVersion(version));

        SaleFileListResp files = saleFileQueryService.get(productId,
                version == null || version.getId() == null ? null : String.valueOf(version.getId()));
        resp.setAttachmentItems(attachmentItems(files));

        IssueListResp issues = issueQueryService.get(productId, null, true);
        resp.setIssues(issueItems(issues));

        resp.setQuota(quota(product));
    }

    private AurumProductParamVersion paramVersion(AurumApprovalInstance instance, AurumProduct product) {
        AurumProductParamVersion byInstance = paramVersionMapper.selectOne(
                Wrappers.<AurumProductParamVersion>lambdaQuery()
                        .eq(AurumProductParamVersion::getReferenceInstanceId, instance.getInstanceCode())
                        .last("limit 1"));
        if (byInstance != null) {
            return byInstance;
        }
        return stateQueryService.loadParamVersion(product.getCurrentParamVersionId());
    }

    private ApprovalContextResp.ParamVersion paramVersion(AurumProductParamVersion version) {
        if (version == null) {
            return null;
        }
        ApprovalContextResp.ParamVersion out = new ApprovalContextResp.ParamVersion();
        out.setNo(version.getVersionNo());
        out.setStatus(version.getParamVersionStatus());
        out.setDiff(diff(version));
        return out;
    }

    /** 与同产品上一版本做字段级差异（param_snapshot 浅层比较）。 */
    private List<ApprovalContextResp.Diff> diff(AurumProductParamVersion version) {
        if (version.getVersionNo() == null || version.getParamSnapshot() == null
                || version.getParamSnapshot().isBlank()) {
            return List.of();
        }
        AurumProductParamVersion previous = paramVersionMapper.selectOne(
                Wrappers.<AurumProductParamVersion>lambdaQuery()
                        .eq(AurumProductParamVersion::getProductId, version.getProductId())
                        .eq(AurumProductParamVersion::getVersionNo, version.getVersionNo() - 1)
                        .last("limit 1"));
        if (previous == null) {
            return List.of();
        }
        JsonNode before = readJson(previous.getParamSnapshot());
        JsonNode after = readJson(version.getParamSnapshot());
        if (before == null || after == null) {
            return List.of();
        }
        Set<String> keys = new HashSet<>();
        before.fieldNames().forEachRemaining(keys::add);
        after.fieldNames().forEachRemaining(keys::add);

        List<ApprovalContextResp.Diff> list = new ArrayList<>();
        for (String key : keys) {
            String b = textOf(before.get(key));
            String a = textOf(after.get(key));
            if (b == null ? a != null : !b.equals(a)) {
                ApprovalContextResp.Diff d = new ApprovalContextResp.Diff();
                d.setFieldCode(key);
                d.setBefore(b);
                d.setAfter(a);
                list.add(d);
            }
        }
        return list;
    }

    private List<ApprovalContextResp.AttachmentItem> attachmentItems(SaleFileListResp files) {
        List<ApprovalContextResp.AttachmentItem> list = new ArrayList<>();
        for (SaleFileListResp.Item item : files.getItems()) {
            ApprovalContextResp.AttachmentItem out = new ApprovalContextResp.AttachmentItem();
            out.setItemCode(item.getItemCode());
            out.setItemName(item.getItemName());
            out.setVerifyStatus(item.getVerifyStatus());
            out.setGenStatus(item.getGenStatus());
            list.add(out);
        }
        return list;
    }

    private List<ApprovalContextResp.IssueItem> issueItems(IssueListResp issues) {
        List<ApprovalContextResp.IssueItem> list = new ArrayList<>();
        for (IssueListResp.Issue issue : issues.getList()) {
            ApprovalContextResp.IssueItem out = new ApprovalContextResp.IssueItem();
            out.setIssueId(issue.getIssueId());
            out.setStatus(issue.getStatus());
            out.setSaleMode(issue.getSaleMode());
            list.add(out);
        }
        return list;
    }

    private Map<String, Object> quota(AurumProduct product) {
        AurumProductQuota quota = quotaMapper.selectOne(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, product.getProductCode())
                .isNull(AurumProductQuota::getIssueId)
                .last("limit 1"));
        if (quota == null) {
            return Map.of("control", false, "totalAmount", "0.00", "availableAmount", "0.00", "unit", "元");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("control", ProductStateQueryService.isTrue(quota.getQuotaControl()));
        map.put("totalAmount", money(quota.getTotalAmount()));
        map.put("availableAmount", money(quota.getAvailableAmount()));
        map.put("unit", "元");
        return map;
    }

    // ==================== 基础 ====================

    private AurumApprovalInstance load(String instanceId) {
        AurumApprovalInstance instance = instanceMapper.selectOne(
                Wrappers.<AurumApprovalInstance>lambdaQuery()
                        .eq(AurumApprovalInstance::getInstanceCode, instanceId)
                        .last("limit 1"));
        if (instance == null && instanceId != null && instanceId.matches("\\d+")) {
            instance = instanceMapper.selectById(Long.valueOf(instanceId));
        }
        if (instance == null) {
            throw new V2BizException(ErrorCodeEnum.APPROVAL_INSTANCE_NOT_EXIST);
        }
        return instance;
    }

    private JsonNode readJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("param_snapshot 解析失败，diff 跳过");
            return null;
        }
    }

    private String textOf(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.isValueNode() ? node.asText() : node.toString();
    }

    private String money(String v) {
        BigDecimal d = v == null || v.isBlank() ? BigDecimal.ZERO : new BigDecimal(v);
        return d.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
