package com.target.ufs.product.service.impl.approval;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ApprovalActionEnum;
import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.target.ufs.product.common.enums.BizTypeEnum;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ChangeStatusEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.other.FlowNode;
import com.target.ufs.product.dto.request.approval.ApprovalHandleRequest;
import com.target.ufs.product.dto.request.approval.ApprovalSubmitRequest;
import com.target.ufs.product.dto.response.approval.ApprovalInstanceDetailVO;
import com.target.ufs.product.dto.response.change.SubmitResultVO;
import com.target.ufs.product.entity.approval.AurumApprovalFlow;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.approval.AurumApprovalNode;
import com.target.ufs.product.entity.approval.AurumApprovalTask;
import com.target.ufs.product.entity.change.AurumProductChange;
import com.target.ufs.product.mapper.approval.AurumApprovalFlowMapper;
import com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper;
import com.target.ufs.product.mapper.approval.AurumApprovalNodeMapper;
import com.target.ufs.product.mapper.approval.AurumApprovalTaskMapper;
import com.target.ufs.product.dto.response.approval.ApprovalTaskVO;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.shelf.AurumProductShelf;
import com.target.ufs.product.mapper.change.AurumProductChangeMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.shelf.AurumProductShelfMapper;
import com.target.ufs.product.service.approval.ApprovalService;
import com.target.ufs.product.service.catalog.ProductCatalogService;
import com.target.ufs.product.service.product.ProductStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

    private final AurumApprovalFlowMapper approvalFlowMapper;
    private final AurumApprovalNodeMapper approvalNodeMapper;
    private final AurumApprovalInstanceMapper approvalInstanceMapper;
    private final AurumApprovalTaskMapper approvalTaskMapper;
    private final AurumProductChangeMapper productChangeMapper;
    private final AurumProductMapper productMapper;
    private final AurumProductShelfMapper shelfMapper;
    private final ProductStateService productStateService;
    private final ProductCatalogService productCatalogService;
    private final ObjectMapper objectMapper;
    private final UserContext userContext;

    /** S14：返回 SubmitResultVO（instanceId + instanceCode） */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SubmitResultVO submit(ApprovalSubmitRequest request, Long operatorId) {
        // C 档：BizTypeEnum.isValid 替换 6 个硬编码字符串比较
        if (!BizTypeEnum.isValid(request.getBizType())) {
            throw new BizException(ErrorCodeEnum.APPROVAL_BIZ_TYPE_INVALID);
        }

        Long exists = approvalInstanceMapper.selectCount(
                new LambdaQueryWrapper<AurumApprovalInstance>()
                        .eq(AurumApprovalInstance::getBizType, request.getBizType())
                        .eq(AurumApprovalInstance::getBizId, String.valueOf(request.getBizId()))
                        .eq(AurumApprovalInstance::getStatus, ApprovalStatusEnum.PENDING.getCode()));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCodeEnum.APPROVAL_BIZ_ALREADY_PENDING);
        }
        if (BizTypeEnum.PRODUCT.getCode().equals(request.getBizType())
                || BizTypeEnum.PRODUCT_ISSUE.getCode().equals(request.getBizType())) {
            AurumProduct product = productMapper.selectById(request.getBizId());
            if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
            if (ApprovalStatusEnum.PENDING.getCode().equals(product.getApprovalStatus())) {
                throw new BizException(ErrorCodeEnum.APPROVAL_BIZ_ALREADY_PENDING);
            }
        }

        String title = resolveBizTitle(request.getBizType(), request.getBizId());
        Long instanceId = startApproval(request.getBizType(), request.getBizId(),
                title, request.getFlowId(), operatorId);

        AurumApprovalInstance inst = approvalInstanceMapper.selectById(instanceId);
        if (inst != null && (BizTypeEnum.PRODUCT.getCode().equals(request.getBizType())
                || BizTypeEnum.PRODUCT_ISSUE.getCode().equals(request.getBizType()))) {
            productStateService.markApprovalPending(request.getBizId(), inst.getInstanceCode(),
                    BizTypeEnum.PRODUCT_ISSUE.getCode().equals(request.getBizType())
                            ? "发行准入审批" : "研发准入审批",
                    operatorId);
        }
        return SubmitResultVO.of(instanceId, inst == null ? null : inst.getInstanceCode());
    }

    private String resolveBizTitle(String bizType, Long bizId) {
        if (BizTypeEnum.PRODUCT.getCode().equals(bizType)
                || BizTypeEnum.PRODUCT_ISSUE.getCode().equals(bizType)) {
            AurumProduct p = productMapper.selectById(bizId);
            if (p != null && StringUtils.hasText(p.getProductName())) return p.getProductName();
        }
        if (BizTypeEnum.CHANGE.getCode().equals(bizType)) {
            AurumProductChange change = productChangeMapper.selectById(bizId);
            if (change != null && StringUtils.hasText(change.getProductName())) return change.getProductName();
        }
        return bizType + "_" + bizId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long startApproval(String bizType, Long bizId, String bizTitle, Long flowId, Long operatorId) {
        AurumApprovalFlow flow = approvalFlowMapper.selectById(flowId);
        if (flow == null) throw new BizException(ErrorCodeEnum.APPROVAL_FLOW_NOT_EXIST);
        if (!"ACTIVE".equals(flow.getStatus())) {
            throw new BizException(ErrorCodeEnum.APPROVAL_FLOW_DISABLED);
        }

        List<AurumApprovalNode> nodeList = approvalNodeMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalNode>()
                        .eq(AurumApprovalNode::getFlowId, flowId)
                        .eq(AurumApprovalNode::getStatus, "ACTIVE")
                        .orderByAsc(AurumApprovalNode::getSortNo)
                        .orderByAsc(AurumApprovalNode::getId));
        boolean selfApproveAllowed = Integer.valueOf(1).equals(flow.getAllowSelfApprove());
        if (!selfApproveAllowed && nodeList.stream()
                .anyMatch(n -> n.getApproverUserId() != null && n.getApproverUserId().equals(operatorId))) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID, "该审批流不允许自审，提交人不得出现在审批节点中");
        }

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        String bizCode = "BIZ-" + ProductDateRangeUtils.todayStr() + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase();

        AurumApprovalInstance instance = new AurumApprovalInstance();
        instance.setInstanceCode("INST-" + UUID.randomUUID().toString().replace("-", ""));
        instance.setFlowId(String.valueOf(flowId));
        instance.setBizType(bizType);
        instance.setBizId(String.valueOf(bizId));
        instance.setBizTitle(renderTitle(flow.getInstanceTitleTemplate(), bizTitle, bizCode));
        instance.setProductId(resolveProductId(bizType, bizId));
        instance.setBizCode(bizCode);
        instance.setUrgency("NORMAL");
        instance.setApprovalType(bizType);
        instance.setStatus(ApprovalStatusEnum.PENDING.getCode());
        instance.setSubmitterId(opId);
        instance.setSubmitterName(userContext.getOperatorName());
        instance.setSubmittedAt(now);
        instance.setCreatedBy(opId);
        instance.setCreatedAt(now);
        instance.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        instance.setVersion(ProductConstants.INITIAL_VERSION);
        approvalInstanceMapper.insert(instance);

        int order = 1;
        for (AurumApprovalNode node : nodeList) {
            AurumApprovalTask task = new AurumApprovalTask();
            task.setInstanceId(String.valueOf(instance.getId()));
            task.setNodeCode(defaultIfBlank(node.getNodeCode(), "NODE_" + order));
            task.setNodeName(defaultIfBlank(node.getNodeName(), "节点" + order));
            task.setNodeOrder(String.valueOf(order));
            task.setApproverId(node.getApproverUserId() == null ? null : String.valueOf(node.getApproverUserId()));
            task.setApproverName(node.getApproverUserName());
            task.setApproverRole("APPROVER");
            task.setTaskStatus(ApprovalStatusEnum.PENDING.getCode());
            task.setCreatedBy(opId);
            task.setCreatedAt(now);
            task.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            task.setVersion(ProductConstants.INITIAL_VERSION);
            approvalTaskMapper.insert(task);
            order++;
        }

        if (nodeList.isEmpty()) {
            for (FlowNode node : parseNodes(flow.getNodeConfig())) {
                AurumApprovalTask task = new AurumApprovalTask();
                task.setInstanceId(String.valueOf(instance.getId()));
                task.setNodeCode(defaultIfBlank(node.getCode(), "NODE_" + order));
                task.setNodeName(defaultIfBlank(node.getName(), "节点" + order));
                task.setNodeOrder(String.valueOf(order));
                task.setApproverRole(defaultIfBlank(node.getRole(), "ADMIN"));
                task.setTaskStatus(ApprovalStatusEnum.PENDING.getCode());
                task.setCreatedBy(opId);
                task.setCreatedAt(now);
                task.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
                task.setVersion(ProductConstants.INITIAL_VERSION);
                approvalTaskMapper.insert(task);
                order++;
            }
        }
        return instance.getId();
    }

    private String renderTitle(String template, String bizTitle, String bizCode) {
        if (!StringUtils.hasText(template)) return bizTitle;
        return template.replace("{产品名称}", bizTitle == null ? "" : bizTitle)
                .replace("{业务编码}", bizCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(ApprovalHandleRequest request, Long operatorId) {
        AurumApprovalTask task = approvalTaskMapper.selectById(request.getTaskId());
        if (task == null) throw new BizException(ErrorCodeEnum.APPROVAL_TASK_NOT_EXIST);
        if (!ApprovalStatusEnum.PENDING.getCode().equals(task.getTaskStatus())) {
            throw new BizException(ErrorCodeEnum.APPROVAL_TASK_HANDLED);
        }

        AurumApprovalInstance instance = approvalInstanceMapper.selectById(Long.valueOf(task.getInstanceId()));
        if (instance == null) throw new BizException(ErrorCodeEnum.APPROVAL_INSTANCE_NOT_EXIST);
        if (!ApprovalStatusEnum.PENDING.getCode().equals(instance.getStatus())) {
            throw new BizException(ErrorCodeEnum.APPROVAL_INSTANCE_FINISHED);
        }

        checkCurrentTask(task);

        // C 档：ApprovalActionEnum 替换字符串比较
        String action = request.getAction();
        if (!ApprovalActionEnum.isValid(action)) {
            throw new BizException(ErrorCodeEnum.APPROVAL_ACTION_INVALID);
        }
        // 转办：更换审批人，任务保持待办
        if (ApprovalActionEnum.TRANSFER.getCode().equals(action)) {
            if (!StringUtils.hasText(request.getApproverId())) {
                throw new BizException(ErrorCodeEnum.PARAM_INVALID, "转办必须指定审批人");
            }
            task.setApproverId(request.getApproverId());
            task.setApproverName(request.getApproverName());
            if (StringUtils.hasText(request.getApproverRole())) task.setApproverRole(request.getApproverRole());
            task.setCommentText(request.getCommentText());
            task.setUpdatedBy(String.valueOf(operatorId));
            task.setUpdatedAt(ProductDateRangeUtils.nowStr());
            approvalTaskMapper.updateById(task);
            return;
        }
        boolean approved = ApprovalActionEnum.APPROVE.getCode().equals(action);
        if (!approved && !StringUtils.hasText(request.getCommentText())) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID, "驳回必须填写审批意见");
        }

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        task.setTaskStatus(approved ? ApprovalStatusEnum.APPROVED.getCode() : ApprovalStatusEnum.REJECTED.getCode());
        task.setApproverId(defaultIfBlank(request.getApproverId(), opId));
        task.setApproverName(defaultIfBlank(request.getApproverName(), userContext.getOperatorName()));
        // P2：三层兜底，approverRole 最终不为 null（与 startApproval 的 "ADMIN" 兜底一致）
        task.setApproverRole(defaultIfBlank(request.getApproverRole(),
                defaultIfBlank(task.getApproverRole(), "ADMIN")));
        task.setCommentText(request.getCommentText());
        task.setHandledAt(now);
        task.setUpdatedBy(opId);
        task.setUpdatedAt(now);
        approvalTaskMapper.updateById(task);

        if (!approved) {
            String strategy = resolveRejectStrategy(instance, task);
            int currentOrder = parseOrder(task.getNodeOrder());
            int targetOrder = "TO_PREV".equals(strategy)
                    ? currentOrder - 1
                    : ("TO_NODE".equals(strategy) ? resolveTargetOrder(instance, task) : 0);
            if (targetOrder >= 1 && targetOrder < currentOrder) {
                resetTasksFrom(String.valueOf(instance.getId()), targetOrder, currentOrder, opId, now);
                return;
            }
            instance.setStatus(ApprovalStatusEnum.REJECTED.getCode());
            instance.setCompletedAt(now);
            instance.setUpdatedBy(opId);
            instance.setUpdatedAt(now);
            approvalInstanceMapper.updateById(instance);
            cancelPendingTasks(task.getInstanceId(), opId, now);
            // C 档：BizTypeEnum.CHANGE.getCode()
            if (BizTypeEnum.CHANGE.getCode().equals(instance.getBizType())) {
                updateChangeStatus(Long.valueOf(instance.getBizId()), ChangeStatusEnum.REJECTED.getCode(), operatorId);
            }
            // v2.1 三维状态回调（PRODUCT / PRODUCT_ISSUE / CHANGE）
            productStateService.onRejected(instance.getBizType(),
                    instance.getProductId() != null ? instance.getProductId() : instance.getBizId(), operatorId);
            return;
        }

        reopenRejectedAfter(task.getInstanceId(), parseOrder(task.getNodeOrder()), opId, now);

        Long pendingCount = approvalTaskMapper.selectCount(
                new LambdaQueryWrapper<AurumApprovalTask>()
                        .eq(AurumApprovalTask::getInstanceId, task.getInstanceId())
                        .eq(AurumApprovalTask::getTaskStatus, ApprovalStatusEnum.PENDING.getCode()));

        if (pendingCount == null || pendingCount == 0) {
            instance.setStatus(ApprovalStatusEnum.APPROVED.getCode());
            instance.setCompletedAt(now);
            instance.setUpdatedBy(opId);
            instance.setUpdatedAt(now);
            approvalInstanceMapper.updateById(instance);
            // C 档：BizTypeEnum.CHANGE.getCode()
            if (BizTypeEnum.CHANGE.getCode().equals(instance.getBizType())) {
                updateChangeStatus(Long.valueOf(instance.getBizId()), ChangeStatusEnum.APPROVED.getCode(), operatorId);
            }
            // v2.1 三维状态回调（PRODUCT / PRODUCT_ISSUE / CHANGE 以产品 ID 定位；SHELF 以上架单 ID 定位）
            String callbackBizId = BizTypeEnum.SHELF.getCode().equals(instance.getBizType())
                    ? instance.getBizId()
                    : (instance.getProductId() != null ? instance.getProductId() : instance.getBizId());
            productStateService.onApproved(instance.getBizType(), callbackBizId, operatorId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdraw(Long instanceId, Long operatorId) {
        AurumApprovalInstance instance = approvalInstanceMapper.selectById(instanceId);
        if (instance == null) throw new BizException(ErrorCodeEnum.APPROVAL_INSTANCE_NOT_EXIST);
        if (!ApprovalStatusEnum.PENDING.getCode().equals(instance.getStatus())) {
            throw new BizException(ErrorCodeEnum.APPROVAL_INSTANCE_FINISHED);
        }
        String opId = String.valueOf(operatorId);
        if (StringUtils.hasText(instance.getSubmitterId()) && !instance.getSubmitterId().equals(opId)) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID, "仅提交人可撤回该审批");
        }

        String now = ProductDateRangeUtils.nowStr();
        instance.setStatus(ApprovalStatusEnum.WITHDRAWN.getCode());
        instance.setCompletedAt(now);
        instance.setUpdatedBy(opId);
        instance.setUpdatedAt(now);
        approvalInstanceMapper.updateById(instance);
        cancelPendingTasks(String.valueOf(instanceId), opId, now);

        if (BizTypeEnum.PRODUCT.getCode().equals(instance.getBizType())
                || BizTypeEnum.PRODUCT_ISSUE.getCode().equals(instance.getBizType())) {
            productStateService.resetApproval(Long.valueOf(instance.getBizId()), operatorId, "撤回审批，退回草稿");
        } else if (BizTypeEnum.CHANGE.getCode().equals(instance.getBizType())) {
            updateChangeStatus(Long.valueOf(instance.getBizId()), ChangeStatusEnum.REJECTED.getCode(), operatorId);
        }
    }

    private String resolveRejectStrategy(AurumApprovalInstance instance, AurumApprovalTask task) {
        List<AurumApprovalNode> nodes = approvalNodeMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalNode>()
                        .eq(AurumApprovalNode::getFlowId, Long.valueOf(instance.getFlowId()))
                        .eq(AurumApprovalNode::getNodeCode, task.getNodeCode()));
        if (nodes.isEmpty()) return "TO_INITIATOR";
        String strategy = nodes.get(0).getRejectStrategy();
        return StringUtils.hasText(strategy) ? strategy : "TO_INITIATOR";
    }

    private int resolveTargetOrder(AurumApprovalInstance instance, AurumApprovalTask task) {
        List<AurumApprovalNode> nodes = approvalNodeMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalNode>()
                        .eq(AurumApprovalNode::getFlowId, Long.valueOf(instance.getFlowId()))
                        .eq(AurumApprovalNode::getNodeCode, task.getNodeCode()));
        if (nodes.isEmpty() || nodes.get(0).getRejectTargetNodeId() == null) return 0;
        AurumApprovalNode target = approvalNodeMapper.selectById(nodes.get(0).getRejectTargetNodeId());
        return target == null || target.getSortNo() == null ? 0 : target.getSortNo();
    }

    private void resetTasksFrom(String instanceId, int targetOrder, int currentOrder,
                                String operatorId, String now) {
        List<AurumApprovalTask> tasks = approvalTaskMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalTask>()
                        .eq(AurumApprovalTask::getInstanceId, instanceId)
                        .orderByAsc(AurumApprovalTask::getNodeOrder));
        for (AurumApprovalTask item : tasks) {
            int order = parseOrder(item.getNodeOrder());
            if (order < targetOrder || order >= currentOrder) continue;
            item.setTaskStatus(ApprovalStatusEnum.PENDING.getCode());
            item.setCommentText(null);
            item.setHandledAt(null);
            item.setUpdatedBy(operatorId);
            item.setUpdatedAt(now);
            approvalTaskMapper.updateById(item);
        }
    }

    private void reopenRejectedAfter(String instanceId, int currentOrder, String operatorId, String now) {
        List<AurumApprovalTask> tasks = approvalTaskMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalTask>()
                        .eq(AurumApprovalTask::getInstanceId, instanceId)
                        .eq(AurumApprovalTask::getTaskStatus, ApprovalStatusEnum.REJECTED.getCode()));
        for (AurumApprovalTask item : tasks) {
            if (parseOrder(item.getNodeOrder()) <= currentOrder) continue;
            item.setTaskStatus(ApprovalStatusEnum.PENDING.getCode());
            item.setCommentText(null);
            item.setHandledAt(null);
            item.setUpdatedBy(operatorId);
            item.setUpdatedAt(now);
            approvalTaskMapper.updateById(item);
        }
    }

    private void cancelPendingTasks(String instanceId, String operatorId, String now) {
        List<AurumApprovalTask> pendingTasks = approvalTaskMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalTask>()
                        .eq(AurumApprovalTask::getInstanceId, instanceId)
                        .eq(AurumApprovalTask::getTaskStatus, ApprovalStatusEnum.PENDING.getCode()));
        for (AurumApprovalTask pending : pendingTasks) {
            pending.setTaskStatus(ApprovalStatusEnum.CANCELLED.getCode());
            pending.setUpdatedBy(operatorId);
            pending.setUpdatedAt(now);
            approvalTaskMapper.updateById(pending);
        }
    }

    @Override
    public ApprovalInstanceDetailVO getInstanceDetail(Long instanceId) {
        AurumApprovalInstance instance = approvalInstanceMapper.selectById(instanceId);
        if (instance == null) throw new BizException(ErrorCodeEnum.APPROVAL_INSTANCE_NOT_EXIST);

        List<AurumApprovalTask> tasks = approvalTaskMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalTask>()
                        .eq(AurumApprovalTask::getInstanceId, String.valueOf(instanceId))
                        .orderByAsc(AurumApprovalTask::getNodeOrder));

        ApprovalInstanceDetailVO vo = new ApprovalInstanceDetailVO();
        vo.setInstance(instance);
        vo.setTasks(tasks);
        return vo;
    }

    @Override
    public Page<AurumApprovalInstance> pageInstances(Integer pageNum, Integer pageSize,
                                                     String bizType, Long bizId, String status) {
        Page<AurumApprovalInstance> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumApprovalInstance> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.hasText(bizType), AurumApprovalInstance::getBizType, bizType)
                .eq(bizId != null, AurumApprovalInstance::getBizId, bizId == null ? null : String.valueOf(bizId))
                .eq(StringUtils.hasText(status), AurumApprovalInstance::getStatus, status)
                .orderByDesc(AurumApprovalInstance::getCreatedAt);
        return approvalInstanceMapper.selectPage(page, wrapper);
    }

    @Override
    public Page<ApprovalTaskVO> pageTodoTasks(Integer pageNum, Integer pageSize,
                                              String approverId, String approverRole,
                                              String status, String bizType, String urgency,
                                              String lifecycleStage, String productCatalogId) {
        java.util.Set<String> productIds = null;
        if (StringUtils.hasText(lifecycleStage) || StringUtils.hasText(productCatalogId)) {
            java.util.Set<String> catalogIds = StringUtils.hasText(productCatalogId)
                    ? productCatalogService.selfAndDescendantIds(productCatalogId) : null;
            productIds = productMapper.selectList(new LambdaQueryWrapper<AurumProduct>()
                            .eq(StringUtils.hasText(lifecycleStage), AurumProduct::getLifecycleStage, lifecycleStage)
                            .in(catalogIds != null, AurumProduct::getProductCatalogId, catalogIds))
                    .stream().map(p -> String.valueOf(p.getId()))
                    .collect(java.util.stream.Collectors.toSet());
            if (productIds.isEmpty()) return new Page<>(pageNum, pageSize);
        }
        List<AurumApprovalInstance> instances = approvalInstanceMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalInstance>()
                        .eq(AurumApprovalInstance::getStatus, ApprovalStatusEnum.PENDING.getCode())
                        .eq(StringUtils.hasText(bizType), AurumApprovalInstance::getBizType, bizType)
                        .eq(StringUtils.hasText(urgency), AurumApprovalInstance::getUrgency, urgency)
                        .in(productIds != null, AurumApprovalInstance::getProductId, productIds));
        if (instances.isEmpty()) return new Page<>(pageNum, pageSize);
        java.util.Map<String, AurumApprovalInstance> instanceMap = instances.stream()
                .collect(java.util.stream.Collectors.toMap(i -> String.valueOf(i.getId()), i -> i, (a, b) -> a));

        LambdaQueryWrapper<AurumApprovalTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(AurumApprovalTask::getInstanceId, instanceMap.keySet())
                .eq(AurumApprovalTask::getTaskStatus, ApprovalStatusEnum.PENDING.getCode())
                .eq(StringUtils.hasText(approverId), AurumApprovalTask::getApproverId, approverId)
                .eq(StringUtils.hasText(approverRole), AurumApprovalTask::getApproverRole, approverRole)
                .orderByDesc(AurumApprovalTask::getCreatedAt);
        List<AurumApprovalTask> allTasks = approvalTaskMapper.selectList(wrapper);

        java.util.Map<String, Integer> minOrderMap = new java.util.HashMap<>();
        for (AurumApprovalTask item : allTasks) {
            int order = parseOrder(item.getNodeOrder());
            minOrderMap.merge(item.getInstanceId(), order, Math::min);
        }
        List<AurumApprovalTask> currentTasks = allTasks.stream()
                .filter(t -> parseOrder(t.getNodeOrder()) == minOrderMap.get(t.getInstanceId()))
                .toList();

        int total = currentTasks.size();
        int from = Math.min(Math.max(pageNum - 1, 0) * pageSize, total);
        int to = Math.min(from + pageSize, total);
        Page<ApprovalTaskVO> result = new Page<>(pageNum, pageSize, total);
        result.setRecords(currentTasks.subList(from, to).stream()
                .map(t -> toTaskVO(t, instanceMap.get(t.getInstanceId())))
                .toList());
        return result;
    }

    @Override
    public Page<ApprovalTaskVO> pageHistory(Integer pageNum, Integer pageSize,
                                            String bizType, String result,
                                            String startDate, String endDate) {
        List<AurumApprovalInstance> instances = approvalInstanceMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalInstance>()
                        .ne(AurumApprovalInstance::getStatus, ApprovalStatusEnum.PENDING.getCode())
                        .eq(StringUtils.hasText(bizType), AurumApprovalInstance::getBizType, bizType)
                        .eq(StringUtils.hasText(result), AurumApprovalInstance::getStatus, result)
                        .ge(StringUtils.hasText(startDate), AurumApprovalInstance::getCompletedAt,
                                normalizeStart(startDate))
                        .le(StringUtils.hasText(endDate), AurumApprovalInstance::getCompletedAt,
                                normalizeEnd(endDate)));
        if (instances.isEmpty()) return new Page<>(pageNum, pageSize);
        java.util.Map<String, AurumApprovalInstance> instanceMap = instances.stream()
                .collect(java.util.stream.Collectors.toMap(i -> String.valueOf(i.getId()), i -> i, (a, b) -> a));

        Page<AurumApprovalTask> page = new Page<>(pageNum, pageSize);
        Page<AurumApprovalTask> taskPage = approvalTaskMapper.selectPage(page,
                new LambdaQueryWrapper<AurumApprovalTask>()
                        .in(AurumApprovalTask::getInstanceId, instanceMap.keySet())
                        .ne(AurumApprovalTask::getTaskStatus, ApprovalStatusEnum.PENDING.getCode())
                        .orderByDesc(AurumApprovalTask::getHandledAt));
        Page<ApprovalTaskVO> voPage = new Page<>(pageNum, pageSize, taskPage.getTotal());
        voPage.setRecords(taskPage.getRecords().stream()
                .map(t -> toTaskVO(t, instanceMap.get(t.getInstanceId())))
                .toList());
        return voPage;
    }

    private String normalizeStart(String date) {
        if (!StringUtils.hasText(date)) return date;
        return date.length() > 10 ? date : date + " 00:00:00:000";
    }

    private String normalizeEnd(String date) {
        if (!StringUtils.hasText(date)) return date;
        return date.length() > 10 ? date : date + " 23:59:59:999";
    }

    private ApprovalTaskVO toTaskVO(AurumApprovalTask task, AurumApprovalInstance instance) {
        ApprovalTaskVO vo = new ApprovalTaskVO();
        vo.setId(String.valueOf(task.getId()));
        vo.setInstanceId(task.getInstanceId());
        vo.setNodeCode(task.getNodeCode());
        vo.setNodeName(task.getNodeName());
        vo.setNodeOrder(task.getNodeOrder());
        vo.setApproverId(task.getApproverId());
        vo.setApproverName(task.getApproverName());
        vo.setApproverRole(task.getApproverRole());
        vo.setTaskStatus(task.getTaskStatus());
        vo.setCommentText(task.getCommentText());
        vo.setHandledAt(task.getHandledAt());
        vo.setCreatedAt(task.getCreatedAt());
        if (instance != null) {
            vo.setInstanceCode(instance.getInstanceCode());
            vo.setBizType(instance.getBizType());
            vo.setBizId(instance.getBizId());
            vo.setBizTitle(instance.getBizTitle());
            vo.setBizCode(instance.getBizCode());
            vo.setProductId(instance.getProductId());
            vo.setUrgency(instance.getUrgency());
            vo.setApprovalType(instance.getApprovalType());
            vo.setInstanceStatus(instance.getStatus());
            vo.setSubmitterId(instance.getSubmitterId());
            vo.setSubmitterName(instance.getSubmitterName());
            vo.setSubmittedAt(instance.getSubmittedAt());
            vo.setCompletedAt(instance.getCompletedAt());
            if (StringUtils.hasText(instance.getProductId())) {
                AurumProduct p = productMapper.selectById(instance.getProductId());
                if (p != null) {
                    vo.setProductName(p.getProductName());
                    vo.setProductCode(p.getProductCode());
                    vo.setLifecycleStage(p.getLifecycleStage());
                    vo.setApprovalStatus(p.getApprovalStatus());
                }
            }
        }
        return vo;
    }

    /** 统一 product_id 解析（BACKEND_V2 §4.9） */
    private String resolveProductId(String bizType, Long bizId) {
        if (BizTypeEnum.PRODUCT.getCode().equals(bizType)
                || BizTypeEnum.PRODUCT_ISSUE.getCode().equals(bizType)) {
            return String.valueOf(bizId);
        }
        if (BizTypeEnum.CHANGE.getCode().equals(bizType)) {
            var change = productChangeMapper.selectById(bizId);
            return change == null ? null : change.getProductId();
        }
        if (BizTypeEnum.SHELF.getCode().equals(bizType)) {
            AurumProductShelf shelf = shelfMapper.selectById(bizId);
            return shelf == null ? null : shelf.getProductId();
        }
        return null;
    }

    private void checkCurrentTask(AurumApprovalTask task) {
        List<AurumApprovalTask> pendingTasks = approvalTaskMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalTask>()
                        .eq(AurumApprovalTask::getInstanceId, task.getInstanceId())
                        .eq(AurumApprovalTask::getTaskStatus, ApprovalStatusEnum.PENDING.getCode()));

        if (CollectionUtils.isEmpty(pendingTasks)) return;

        int currentOrder = parseOrder(task.getNodeOrder());
        int minOrder = pendingTasks.stream()
                .map(AurumApprovalTask::getNodeOrder)
                .map(this::parseOrder)
                .min(Integer::compareTo)
                .orElse(currentOrder);

        if (currentOrder != minOrder) {
            throw new BizException(ErrorCodeEnum.APPROVAL_ORDER_INVALID);
        }
    }

    private void updateChangeStatus(Long changeId, String status, Long operatorId) {
        AurumProductChange change = productChangeMapper.selectById(changeId);
        if (change == null) return;
        change.setStatus(status);
        change.setUpdatedBy(String.valueOf(operatorId));
        change.setUpdatedAt(ProductDateRangeUtils.nowStr());
        productChangeMapper.updateById(change);
    }

    private List<FlowNode> parseNodes(String nodeConfig) {
        if (!StringUtils.hasText(nodeConfig)) return defaultNodes();
        try {
            List<FlowNode> nodes = objectMapper.readValue(nodeConfig, new TypeReference<List<FlowNode>>() {});
            if (!CollectionUtils.isEmpty(nodes)) return nodes;
        } catch (Exception ignored) {}
        return defaultNodes();
    }

    private List<FlowNode> defaultNodes() {
        List<FlowNode> nodes = new ArrayList<>();
        FlowNode n1 = new FlowNode(); n1.setCode("NODE_1"); n1.setName("初审"); n1.setRole("PRODUCT_MANAGER"); nodes.add(n1);
        FlowNode n2 = new FlowNode(); n2.setCode("NODE_2"); n2.setName("复核"); n2.setRole("RISK_MANAGER"); nodes.add(n2);
        FlowNode n3 = new FlowNode(); n3.setCode("NODE_3"); n3.setName("终审"); n3.setRole("COMPLIANCE_MANAGER"); nodes.add(n3);
        return nodes;
    }

    private int parseOrder(String value) {
        try { return Integer.parseInt(value); } catch (Exception e) { return Integer.MAX_VALUE; }
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
