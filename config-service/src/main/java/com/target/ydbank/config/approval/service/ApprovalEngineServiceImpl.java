package com.target.ydbank.config.approval.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.approval.dto.ApproveDTO;
import com.target.ydbank.config.approval.dto.HistoryVO;
import com.target.ydbank.config.approval.dto.InstanceDetailVO;
import com.target.ydbank.config.approval.dto.InstanceQueryDTO;
import com.target.ydbank.config.approval.dto.InstanceVO;
import com.target.ydbank.config.approval.dto.NodeSnapshotDTO;
import com.target.ydbank.config.approval.dto.RejectDTO;
import com.target.ydbank.config.approval.dto.ReturnDTO;
import com.target.ydbank.config.approval.dto.SubmitDTO;
import com.target.ydbank.config.approval.dto.TaskQueryDTO;
import com.target.ydbank.config.approval.dto.TaskVO;
import com.target.ydbank.config.approval.dto.TransferDTO;
import com.target.ydbank.config.approval.entity.PltApprovalDelegate;
import com.target.ydbank.config.approval.entity.PltApprovalFlow;
import com.target.ydbank.config.approval.entity.PltApprovalHistory;
import com.target.ydbank.config.approval.entity.PltApprovalInstance;
import com.target.ydbank.config.approval.entity.PltApprovalNode;
import com.target.ydbank.config.approval.entity.PltApprovalTask;
import com.target.ydbank.config.approval.enums.ApprovalAction;
import com.target.ydbank.config.approval.enums.ApprovalUrgency;
import com.target.ydbank.config.approval.enums.BackStrategy;
import com.target.ydbank.config.approval.enums.DelegateStatus;
import com.target.ydbank.config.approval.enums.FlowStatus;
import com.target.ydbank.config.approval.enums.InstanceStatus;
import com.target.ydbank.config.approval.enums.TaskStatus;
import com.target.ydbank.config.approval.mapper.PltApprovalDelegateMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalFlowMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalHistoryMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalInstanceMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalNodeMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalTaskMapper;
import com.target.ydbank.config.approval.support.ApprovalSnapshotSupport;
import com.target.ydbank.config.org.entity.SysUser;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysUserMapper;
import com.target.ydbank.config.platform.service.PlatformCalendarService;
import com.target.ydbank.config.support.ModuleScope;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 审批引擎实现。
 * <p>
 * 关键约束：提交时快照节点配置（R-016），无可用模板时业务数据已保存并置待审批（R-017），
 * 时限一律按任务所属模块工作日计算（R-018），连续两次超时后重提升级紧急（R-019），
 * 全部状态流转使用条件更新（R-034），写操作携带幂等键（R-035）。
 */
@Service
public class ApprovalEngineServiceImpl implements ApprovalEngineService {

    /** 提交幂等业务类型 */
    private static final String BIZ_TYPE_SUBMIT = "APPROVAL_SUBMIT";

    /** 手动提交幂等业务类型 */
    private static final String BIZ_TYPE_MANUAL = "APPROVAL_MANUAL_SUBMIT";

    /** 通过幂等业务类型 */
    private static final String BIZ_TYPE_APPROVE = "APPROVAL_APPROVE";

    /** 拒绝幂等业务类型 */
    private static final String BIZ_TYPE_REJECT = "APPROVAL_REJECT";

    /** 退回幂等业务类型 */
    private static final String BIZ_TYPE_RETURN = "APPROVAL_RETURN";

    /** 转办幂等业务类型 */
    private static final String BIZ_TYPE_TRANSFER = "APPROVAL_TRANSFER";

    /** 终止幂等业务类型 */
    private static final String BIZ_TYPE_TERMINATE = "APPROVAL_TERMINATE";

    /** 提醒幂等业务类型 */
    private static final String BIZ_TYPE_REMIND = "APPROVAL_REMIND";

    /** 标题模板占位符 */
    private static final String BIZ_TITLE_PLACEHOLDER = "${bizTitle}";

    /** 连续超时次数阈值：达到即重提升级为紧急（R-019） */
    private static final int TIMEOUT_ESCALATE_THRESHOLD = 2;

    /** 工作日推算的最大自然日跨度，超出即退化为自然日，避免日历异常导致死循环 */
    private static final int MAX_WORKDAY_SCAN_DAYS = 366;

    /** 默认页码 */
    private static final long DEFAULT_PAGE_NUM = 1L;

    /** 默认每页条数 */
    private static final long DEFAULT_PAGE_SIZE = 10L;

    private final PltApprovalFlowMapper pltApprovalFlowMapper;

    private final PltApprovalNodeMapper pltApprovalNodeMapper;

    private final PltApprovalInstanceMapper pltApprovalInstanceMapper;

    private final PltApprovalTaskMapper pltApprovalTaskMapper;

    private final PltApprovalHistoryMapper pltApprovalHistoryMapper;

    private final PltApprovalDelegateMapper pltApprovalDelegateMapper;

    private final SysUserMapper sysUserMapper;

    private final PlatformCalendarService platformCalendarService;

    private final StringRedisTemplate redisTemplate;

    private final ApprovalSnapshotSupport approvalSnapshotSupport;

    public ApprovalEngineServiceImpl(PltApprovalFlowMapper pltApprovalFlowMapper,
                                     PltApprovalNodeMapper pltApprovalNodeMapper,
                                     PltApprovalInstanceMapper pltApprovalInstanceMapper,
                                     PltApprovalTaskMapper pltApprovalTaskMapper,
                                     PltApprovalHistoryMapper pltApprovalHistoryMapper,
                                     PltApprovalDelegateMapper pltApprovalDelegateMapper,
                                     SysUserMapper sysUserMapper,
                                     PlatformCalendarService platformCalendarService,
                                     StringRedisTemplate redisTemplate,
                                     ApprovalSnapshotSupport approvalSnapshotSupport) {
        this.pltApprovalFlowMapper = pltApprovalFlowMapper;
        this.pltApprovalNodeMapper = pltApprovalNodeMapper;
        this.pltApprovalInstanceMapper = pltApprovalInstanceMapper;
        this.pltApprovalTaskMapper = pltApprovalTaskMapper;
        this.pltApprovalHistoryMapper = pltApprovalHistoryMapper;
        this.pltApprovalDelegateMapper = pltApprovalDelegateMapper;
        this.sysUserMapper = sysUserMapper;
        this.platformCalendarService = platformCalendarService;
        this.redisTemplate = redisTemplate;
        this.approvalSnapshotSupport = approvalSnapshotSupport;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String submit(SubmitDTO dto, String idempotentKey) {
        String module = resolveTargetModule(dto.getModuleCode());
        return withIdempotent(BIZ_TYPE_SUBMIT, idempotentKey,
                () -> ModuleScope.inModule(module, () -> doSubmit(module, dto)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void manualSubmit(Long instanceId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_MANUAL, idempotentKey, () -> {
            PltApprovalInstance instance = requireInstance(instanceId);
            if (!InstanceStatus.PENDING_SUBMIT.name().equals(instance.getStatus())) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            PltApprovalFlow flow = findEnabledFlow(instance.getBizType());
            if (flow == null) {
                throw new BizException(ErrorCode.FLOW_NOT_FOUND);
            }
            List<PltApprovalNode> nodes = listEnabledNodes(flow.getId());
            if (nodes.isEmpty()) {
                throw new BizException(ErrorCode.NODE_ORDER_INVALID, "审批流至少保留一个节点");
            }
            Long operatorId = requireUser();
            String operatorName = loadUserName(operatorId);
            LocalDateTime now = LocalDateTime.now();
            PltApprovalNode firstNode = nodes.get(0);
            List<SysUser> approvers = resolveApprovers(approvalSnapshotSupport.toSnapshot(firstNode));
            ApprovalUrgency urgency = ApprovalUrgency.fromCode(instance.getUrgency());
            LocalDateTime deadline = addWorkdays(now, urgency.getFlowWorkdays(), instance.getModuleCode());
            if (pltApprovalInstanceMapper.advanceNode(instance.getId(), InstanceStatus.PENDING_SUBMIT.name(),
                    InstanceStatus.APPROVING.name(), firstNode.getId(), firstNode.getNodeName(), deadline,
                    operatorId) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            instance.setFlowId(flow.getId());
            instance.setFlowName(flow.getFlowName());
            instance.setCurrentNodeId(firstNode.getId());
            instance.setCurrentNodeName(firstNode.getNodeName());
            instance.setDeadline(deadline);
            instance.setNodeSnapshot(approvalSnapshotSupport.write(nodes));
            if (pltApprovalInstanceMapper.updateById(instance) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            createTasks(instance, approvalSnapshotSupport.toSnapshot(firstNode), approvers, urgency, now);
            writeHistory(instance, null, firstNode.getId(), firstNode.getNodeName(), ApprovalAction.SUBMIT,
                    operatorId, operatorName, "手动提交", now, null);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long taskId, ApproveDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_APPROVE, idempotentKey, () -> {
            PltApprovalTask task = requirePendingTask(taskId);
            PltApprovalInstance instance = requireInstance(task.getInstanceId());
            Long operatorId = requireUser();
            String operatorName = loadUserName(operatorId);
            assertAssignee(task, instance, operatorId);
            NodeSnapshotDTO node = approvalSnapshotSupport.requireNode(instance, task.getNodeId());
            String opinion = dto == null ? null : dto.getOpinion();
            if (Integer.valueOf(1).equals(node.getOpinionRequired()) && !StringUtils.hasText(opinion)) {
                throw new BizException(ErrorCode.OPINION_REQUIRED);
            }
            LocalDateTime now = LocalDateTime.now();
            Integer stayMinutes = stayMinutes(task.getStartTime(), now);
            if (pltApprovalTaskMapper.casFinish(taskId, TaskStatus.PENDING.name(), TaskStatus.APPROVED.name(),
                    opinion, now, stayMinutes, operatorId) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            writeHistory(instance, taskId, node.getNodeId(), node.getNodeName(), ApprovalAction.APPROVE,
                    operatorId, operatorName, opinion, now, stayMinutes);
            closePendingTasks(instance.getId(), operatorId);
            advanceOrFinish(instance, node, operatorId, now);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long taskId, RejectDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_REJECT, idempotentKey, () -> {
            PltApprovalTask task = requirePendingTask(taskId);
            PltApprovalInstance instance = requireInstance(task.getInstanceId());
            Long operatorId = requireUser();
            String operatorName = loadUserName(operatorId);
            assertAssignee(task, instance, operatorId);
            NodeSnapshotDTO node = approvalSnapshotSupport.requireNode(instance, task.getNodeId());
            String opinion = dto == null ? null : dto.getOpinion();
            if (!StringUtils.hasText(opinion)) {
                throw new BizException(ErrorCode.OPINION_REQUIRED);
            }
            LocalDateTime now = LocalDateTime.now();
            Integer stayMinutes = stayMinutes(task.getStartTime(), now);
            if (pltApprovalTaskMapper.casFinish(taskId, TaskStatus.PENDING.name(), TaskStatus.REJECTED.name(),
                    opinion, now, stayMinutes, operatorId) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            writeHistory(instance, taskId, node.getNodeId(), node.getNodeName(), ApprovalAction.REJECT,
                    operatorId, operatorName, opinion, now, stayMinutes);
            closePendingTasks(instance.getId(), operatorId);
            if (pltApprovalInstanceMapper.casUpdateStatus(instance.getId(), InstanceStatus.APPROVING.name(),
                    InstanceStatus.REJECTED.name(), now, operatorId) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnBack(Long taskId, ReturnDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_RETURN, idempotentKey, () -> {
            PltApprovalTask task = requirePendingTask(taskId);
            PltApprovalInstance instance = requireInstance(task.getInstanceId());
            Long operatorId = requireUser();
            String operatorName = loadUserName(operatorId);
            assertAssignee(task, instance, operatorId);
            NodeSnapshotDTO node = approvalSnapshotSupport.requireNode(instance, task.getNodeId());
            String opinion = dto == null ? null : dto.getOpinion();
            LocalDateTime now = LocalDateTime.now();
            Integer stayMinutes = stayMinutes(task.getStartTime(), now);
            // 先校验退回动作是否合法，非法退回直接报错且不做任何状态变更
            BackStrategy strategy = parseBackStrategy(node.getBackStrategy());
            List<NodeSnapshotDTO> nodes = approvalSnapshotSupport.parse(instance);
            int index = approvalSnapshotSupport.indexOfNode(nodes, node.getNodeId());
            NodeSnapshotDTO target = strategy == BackStrategy.TERMINATE ? null
                    : resolveBackTarget(nodes, node, strategy, index);
            if (pltApprovalTaskMapper.casFinish(taskId, TaskStatus.PENDING.name(), TaskStatus.RETURNED.name(),
                    opinion, now, stayMinutes, operatorId) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            writeHistory(instance, taskId, node.getNodeId(), node.getNodeName(), ApprovalAction.RETURN,
                    operatorId, operatorName, opinion, now, stayMinutes);
            closePendingTasks(instance.getId(), operatorId);
            if (strategy == BackStrategy.TERMINATE) {
                terminateInstance(instance, operatorId, now);
                return null;
            }
            List<SysUser> approvers = resolveApprovers(target);
            ApprovalUrgency urgency = ApprovalUrgency.fromCode(instance.getUrgency());
            if (pltApprovalInstanceMapper.advanceNode(instance.getId(), InstanceStatus.APPROVING.name(),
                    InstanceStatus.APPROVING.name(), target.getNodeId(), target.getNodeName(),
                    instance.getDeadline(), operatorId) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            createTasks(instance, target, approvers, urgency, now);
            return null;
        });
    }

    /**
     * 解析退回目标节点：退回上一节点取前序节点，退回指定节点按目标节点编号定位；
     * 首节点没有前一节点，任何后退动作都不成立，一律拒绝而不是静默降级。
     */
    private NodeSnapshotDTO resolveBackTarget(List<NodeSnapshotDTO> nodes, NodeSnapshotDTO current,
                                              BackStrategy strategy, int currentIndex) {
        if (currentIndex < 0) {
            throw new BizException(ErrorCode.NODE_NOT_FOUND, "当前节点不在实例节点快照中");
        }
        if (currentIndex == 0) {
            throw new BizException(ErrorCode.NODE_ORDER_INVALID,
                    "节点「" + current.getNodeName() + "」是首节点，没有上一节点，不能退回");
        }
        if (strategy != BackStrategy.SPECIFIED_NODE) {
            return nodes.get(currentIndex - 1);
        }
        String targetCode = current.getBackTargetNodeCode();
        NodeSnapshotDTO target = nodes.stream()
                .filter(item -> targetCode != null && targetCode.equals(item.getNodeCode()))
                .findFirst().orElse(null);
        if (target == null) {
            throw new BizException(ErrorCode.NODE_NOT_FOUND, "退回目标节点不存在");
        }
        if (approvalSnapshotSupport.indexOfNode(nodes, target.getNodeId()) >= currentIndex) {
            throw new BizException(ErrorCode.NODE_ORDER_INVALID, "退回目标节点必须是当前节点之前的节点");
        }
        return target;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transfer(Long taskId, TransferDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_TRANSFER, idempotentKey, () -> {
            PltApprovalTask task = requirePendingTask(taskId);
            PltApprovalInstance instance = requireInstance(task.getInstanceId());
            Long operatorId = requireUser();
            String operatorName = loadUserName(operatorId);
            assertAssignee(task, instance, operatorId);
            Long targetUserId = dto == null ? null : dto.getTargetUserId();
            if (targetUserId == null) {
                throw new BizException(ErrorCode.PARAM_MISSING, "转办目标用户不能为空");
            }
            if (targetUserId.equals(task.getApproverId())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "转办目标用户不能与当前审批人相同");
            }
            SysUser target = sysUserMapper.selectById(targetUserId);
            if (target == null) {
                throw new BizException(ErrorCode.USER_NOT_FOUND);
            }
            if (!OrgStatus.ENABLED.name().equals(target.getStatus())) {
                throw new BizException(ErrorCode.ACCOUNT_DISABLED);
            }
            if (pltApprovalTaskMapper.transfer(taskId, task.getApproverId(), target.getId(),
                    target.getRealName(), operatorId) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            LocalDateTime now = LocalDateTime.now();
            writeHistory(instance, taskId, task.getNodeId(), task.getNodeName(), ApprovalAction.TRANSFER,
                    operatorId, operatorName, dto.getOpinion(), now, null);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void terminate(Long instanceId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_TERMINATE, idempotentKey, () -> {
            PltApprovalInstance instance = requireInstance(instanceId);
            Long operatorId = requireUser();
            String operatorName = loadUserName(operatorId);
            terminateInstance(instance, operatorId, LocalDateTime.now());
            writeHistory(instance, null, instance.getCurrentNodeId(), instance.getCurrentNodeName(),
                    ApprovalAction.TERMINATE, operatorId, operatorName, "终止流程", LocalDateTime.now(), null);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remind(Long taskId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_REMIND, idempotentKey, () -> {
            PltApprovalTask task = requirePendingTask(taskId);
            PltApprovalInstance instance = requireInstance(task.getInstanceId());
            Long operatorId = requireUser();
            writeHistory(instance, taskId, task.getNodeId(), task.getNodeName(), ApprovalAction.REMIND,
                    operatorId, loadUserName(operatorId), "手动提醒", LocalDateTime.now(), null);
            return null;
        });
    }

    @Override
    public long pendingCount() {
        Long userId = requireUser();
        long total = pltApprovalTaskMapper.countPendingByApprover(userId);
        for (Long delegatorId : delegatorIds(userId)) {
            total += pltApprovalTaskMapper.countPendingByApprover(delegatorId);
        }
        return total;
    }

    @Override
    public Page<TaskVO> pageTasks(TaskQueryDTO query) {
        Long userId = requireUser();
        String module = ModuleScope.resolve(query.getModuleCode());
        return ModuleScope.inModule(module, () -> {
            List<Long> approverIds = new ArrayList<>();
            approverIds.add(userId);
            approverIds.addAll(delegatorIds(userId));
            String status = StringUtils.hasText(query.getStatus())
                    ? query.getStatus() : TaskStatus.PENDING.name();
            Page<PltApprovalTask> page = pltApprovalTaskMapper.selectPage(
                    new Page<>(pageNum(query.getPageNum()), pageSize(query.getPageSize())),
                    Wrappers.<PltApprovalTask>lambdaQuery()
                            .in(PltApprovalTask::getApproverId, approverIds)
                            .eq(PltApprovalTask::getStatus, status)
                            .eq(StringUtils.hasText(query.getUrgency()), PltApprovalTask::getUrgency,
                                    query.getUrgency())
                            .orderByAsc(PltApprovalTask::getDeadline)
                            .orderByDesc(PltApprovalTask::getId));
            Map<Long, PltApprovalInstance> instances = loadInstances(page.getRecords());
            Page<TaskVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
            result.setRecords(page.getRecords().stream()
                    .map(task -> toVO(task, instances.get(task.getInstanceId()))).toList());
            return result;
        });
    }

    @Override
    public Page<InstanceVO> pageSubmitted(InstanceQueryDTO query) {
        Long userId = requireUser();
        String module = ModuleScope.resolve(query.getModuleCode());
        return ModuleScope.inModule(module, () -> {
            Page<PltApprovalInstance> page = pltApprovalInstanceMapper.selectPage(
                    new Page<>(pageNum(query.getPageNum()), pageSize(query.getPageSize())),
                    Wrappers.<PltApprovalInstance>lambdaQuery()
                            .eq(PltApprovalInstance::getSubmitUserId, userId)
                            .eq(StringUtils.hasText(query.getStatus()), PltApprovalInstance::getStatus,
                                    query.getStatus())
                            .eq(StringUtils.hasText(query.getBizType()), PltApprovalInstance::getBizType,
                                    query.getBizType())
                            .orderByDesc(PltApprovalInstance::getId));
            Page<InstanceVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
            result.setRecords(page.getRecords().stream().map(this::toVO).toList());
            return result;
        });
    }

    @Override
    public List<InstanceVO> listCarbonCopy(String moduleCode) {
        Long userId = requireUser();
        String module = ModuleScope.resolve(moduleCode);
        return ModuleScope.inModule(module, () -> {
            List<Long> flowIds = new ArrayList<>();
            for (PltApprovalFlow flow : pltApprovalFlowMapper.selectList(Wrappers.<PltApprovalFlow>lambdaQuery()
                    .isNotNull(PltApprovalFlow::getCcUserIds))) {
                if (containsUser(flow.getCcUserIds(), userId)) {
                    flowIds.add(flow.getId());
                }
            }
            if (flowIds.isEmpty()) {
                return List.of();
            }
            return pltApprovalInstanceMapper.selectList(Wrappers.<PltApprovalInstance>lambdaQuery()
                            .in(PltApprovalInstance::getFlowId, flowIds)
                            .orderByDesc(PltApprovalInstance::getId))
                    .stream().map(this::toVO).toList();
        });
    }

    @Override
    public InstanceDetailVO getInstance(Long instanceId) {
        PltApprovalInstance instance = requireInstance(instanceId);
        InstanceDetailVO vo = new InstanceDetailVO();
        copyInstance(instance, vo);
        vo.setTasks(pltApprovalTaskMapper.selectByInstance(instanceId).stream()
                .map(task -> toVO(task, instance)).toList());
        vo.setHistories(listHistory(instanceId));
        return vo;
    }

    @Override
    public List<HistoryVO> listHistory(Long instanceId) {
        requireInstance(instanceId);
        return pltApprovalHistoryMapper.selectList(Wrappers.<PltApprovalHistory>lambdaQuery()
                        .eq(PltApprovalHistory::getInstanceId, instanceId)
                        .orderByAsc(PltApprovalHistory::getActionTime)
                        .orderByAsc(PltApprovalHistory::getId))
                .stream().map(this::toVO).toList();
    }

    @Override
    public InstanceVO getInstanceByBiz(String moduleCode, String bizType, String bizId) {
        String module = resolveTargetModule(moduleCode);
        return ModuleScope.inModule(module, () -> {
            List<PltApprovalInstance> instances = pltApprovalInstanceMapper.selectList(
                    Wrappers.<PltApprovalInstance>lambdaQuery()
                            .eq(PltApprovalInstance::getBizType, bizType)
                            .eq(PltApprovalInstance::getBizId, bizId)
                            .orderByDesc(PltApprovalInstance::getId));
            return instances.isEmpty() ? null : toVO(instances.get(0));
        });
    }

    @Override
    public long countPendingTasks(Long userId, String moduleCode) {
        String module = resolveTargetModule(moduleCode);
        return ModuleScope.inModule(module, () -> pltApprovalTaskMapper.countPendingByApprover(userId));
    }

    @Override
    public boolean hasEnabledFlow(String moduleCode, String bizType) {
        String module = resolveTargetModule(moduleCode);
        return ModuleScope.inModule(module, () -> findEnabledFlow(bizType) != null);
    }

    /**
     * 提交主流程：按启用模板建实例、首个节点任务与节点快照；无模板时落待审批（R-017）。
     */
    private String doSubmit(String module, SubmitDTO dto) {
        Long submitUserId = requireUser();
        String submitUserName = loadUserName(submitUserId);
        LocalDateTime now = LocalDateTime.now();
        PltApprovalFlow flow = findEnabledFlow(dto.getBizType());
        ApprovalUrgency urgency = resolveUrgency(dto);
        PltApprovalInstance instance = new PltApprovalInstance();
        instance.setModuleCode(module);
        instance.setInstanceNo(generateInstanceNo());
        instance.setBizType(dto.getBizType());
        instance.setBizId(dto.getBizId());
        instance.setBizNo(dto.getBizNo());
        instance.setTitle(buildTitle(flow, dto.getBizTitle()));
        instance.setUrgency(urgency.name());
        instance.setSubmitUserId(submitUserId);
        instance.setSubmitUserName(submitUserName);
        instance.setSubmitTime(now);
        instance.setTimeoutCount(0);
        instance.setDeadline(addWorkdays(now, urgency.getFlowWorkdays(), module));
        instance.setRemark(dto.getRemark());
        if (flow == null) {
            instance.setStatus(InstanceStatus.PENDING_SUBMIT.name());
            pltApprovalInstanceMapper.insert(instance);
            writeHistory(instance, null, null, null, ApprovalAction.SUBMIT, submitUserId, submitUserName,
                    "无可用审批模板，置为待审批", now, null);
            return instance.getInstanceNo();
        }
        List<PltApprovalNode> nodes = listEnabledNodes(flow.getId());
        if (nodes.isEmpty()) {
            throw new BizException(ErrorCode.NODE_ORDER_INVALID, "审批流至少保留一个节点");
        }
        PltApprovalNode firstNode = nodes.get(0);
        NodeSnapshotDTO firstSnapshot = approvalSnapshotSupport.toSnapshot(firstNode);
        List<SysUser> approvers = resolveApprovers(firstSnapshot);
        instance.setFlowId(flow.getId());
        instance.setFlowName(flow.getFlowName());
        instance.setCurrentNodeId(firstNode.getId());
        instance.setCurrentNodeName(firstNode.getNodeName());
        instance.setStatus(InstanceStatus.APPROVING.name());
        instance.setNodeSnapshot(approvalSnapshotSupport.write(nodes));
        pltApprovalInstanceMapper.insert(instance);
        createTasks(instance, firstSnapshot, approvers, urgency, now);
        writeHistory(instance, null, firstNode.getId(), firstNode.getNodeName(), ApprovalAction.SUBMIT,
                submitUserId, submitUserName, dto.getRemark(), now, null);
        return instance.getInstanceNo();
    }

    /**
     * 终审通过或推进到下一节点。
     */
    private void advanceOrFinish(PltApprovalInstance instance, NodeSnapshotDTO currentNode, Long operatorId,
                                 LocalDateTime now) {
        List<NodeSnapshotDTO> nodes = approvalSnapshotSupport.parse(instance);
        int index = approvalSnapshotSupport.indexOfNode(nodes, currentNode.getNodeId());
        if (index < 0 || index >= nodes.size() - 1) {
            if (pltApprovalInstanceMapper.casUpdateStatus(instance.getId(), InstanceStatus.APPROVING.name(),
                    InstanceStatus.APPROVED.name(), now, operatorId) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            return;
        }
        NodeSnapshotDTO next = nodes.get(index + 1);
        List<SysUser> approvers = resolveApprovers(next);
        if (pltApprovalInstanceMapper.advanceNode(instance.getId(), InstanceStatus.APPROVING.name(),
                InstanceStatus.APPROVING.name(), next.getNodeId(), next.getNodeName(),
                instance.getDeadline(), operatorId) == 0) {
            throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
        }
        createTasks(instance, next, approvers, ApprovalUrgency.fromCode(instance.getUrgency()), now);
    }

    /**
     * 实例终止：状态条件更新并关闭其余在途任务，超时、终止均须留痕。
     */
    private void terminateInstance(PltApprovalInstance instance, Long operatorId, LocalDateTime now) {
        if (pltApprovalInstanceMapper.casUpdateStatus(instance.getId(), InstanceStatus.APPROVING.name(),
                InstanceStatus.TERMINATED.name(), now, operatorId) == 0
                && pltApprovalInstanceMapper.casUpdateStatus(instance.getId(),
                InstanceStatus.PENDING_SUBMIT.name(), InstanceStatus.TERMINATED.name(), now, operatorId) == 0) {
            throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
        }
        closePendingTasks(instance.getId(), operatorId);
    }

    /**
     * 按节点快照生成审批任务，节点时限按模块工作日计算（R-018）。
     */
    private void createTasks(PltApprovalInstance instance, NodeSnapshotDTO node, List<SysUser> approvers,
                             ApprovalUrgency urgency, LocalDateTime now) {
        int workdays = node.getTimeoutWorkdays() == null
                ? urgency.getNodeWorkdays() : node.getTimeoutWorkdays();
        LocalDateTime deadline = addWorkdays(now, workdays, instance.getModuleCode());
        for (SysUser approver : approvers) {
            PltApprovalTask task = new PltApprovalTask();
            task.setModuleCode(instance.getModuleCode());
            task.setInstanceId(instance.getId());
            task.setNodeId(node.getNodeId());
            task.setNodeName(node.getNodeName());
            task.setNodeSeq(node.getNodeSeq());
            task.setApproverId(approver.getId());
            task.setApproverName(approver.getRealName());
            task.setUrgency(urgency.name());
            task.setStatus(TaskStatus.PENDING.name());
            task.setStartTime(now);
            task.setDeadline(deadline);
            pltApprovalTaskMapper.insert(task);
        }
    }

    /**
     * 解析节点审批人：仅支持指定人，取固定用户，解析为空即拒绝提交。
     */
    private List<SysUser> resolveApprovers(NodeSnapshotDTO node) {
        if (node.getApproverId() == null) {
            throw new BizException(ErrorCode.APPROVER_UNRESOLVED);
        }
        SysUser approver = sysUserMapper.selectById(node.getApproverId());
        if (approver == null || !OrgStatus.ENABLED.name().equals(approver.getStatus())) {
            throw new BizException(ErrorCode.APPROVER_UNRESOLVED);
        }
        return List.of(approver);
    }

    /**
     * 处理人校验：任务审批人本人、有效期内被委托人、节点指定代理人三者之一。
     */
    private void assertAssignee(PltApprovalTask task, PltApprovalInstance instance, Long userId) {
        if (userId.equals(task.getApproverId())) {
            return;
        }
        if (pltApprovalDelegateMapper.countEffective(task.getApproverId(), userId, instance.getBizType(),
                LocalDate.now()) > 0) {
            return;
        }
        NodeSnapshotDTO node = approvalSnapshotSupport.findNode(instance, task.getNodeId());
        if (node != null && userId.equals(node.getDelegateUserId())) {
            return;
        }
        throw new BizException(ErrorCode.TASK_NOT_ASSIGNED);
    }

    private void closePendingTasks(Long instanceId, Long operatorId) {
        pltApprovalTaskMapper.returnPendingByInstance(instanceId, operatorId);
    }

    /**
     * 紧急程度：同一业务最近实例累计超时达两次即升为紧急（R-019）。
     */
    private ApprovalUrgency resolveUrgency(SubmitDTO dto) {
        PltApprovalInstance latest = pltApprovalInstanceMapper.selectLatestByBiz(dto.getBizType(), dto.getBizId());
        if (latest != null && latest.getTimeoutCount() != null
                && latest.getTimeoutCount() >= TIMEOUT_ESCALATE_THRESHOLD) {
            return ApprovalUrgency.URGENT;
        }
        return ApprovalUrgency.fromCode(dto.getUrgency());
    }

    /**
     * 按模块工作日推进：日历缺失时退化为自然日并记录日志口径（待确认项见 docs/progress.md）。
     */
    private LocalDateTime addWorkdays(LocalDateTime from, int workdays, String moduleCode) {
        if (from == null || workdays <= 0) {
            return from;
        }
        try {
            return ModuleScope.inModule(moduleCode, () -> {
                LocalDate date = from.toLocalDate();
                LocalDate limit = date.plusDays(MAX_WORKDAY_SCAN_DAYS);
                int counted = 0;
                while (counted < workdays) {
                    if (date.isAfter(limit)) {
                        return from.plusDays(workdays);
                    }
                    date = date.plusDays(1);
                    if (platformCalendarService.isWorkday(date)) {
                        counted++;
                    }
                }
                return date.atTime(from.toLocalTime());
            });
        } catch (BizException ex) {
            if (ex.getCode() == ErrorCode.WORK_DATE_NOT_FOUND.getCode()) {
                return from.plusDays(workdays);
            }
            throw ex;
        }
    }

    /**
     * 标题生成：固定前缀替换 ${bizTitle} 后拼接自定义后缀。
     */
    private String buildTitle(PltApprovalFlow flow, String bizTitle) {
        if (flow == null || !StringUtils.hasText(flow.getTitlePrefix())) {
            return bizTitle;
        }
        String prefix = flow.getTitlePrefix().replace(BIZ_TITLE_PLACEHOLDER, bizTitle);
        return prefix + (flow.getTitleSuffix() == null ? "" : flow.getTitleSuffix());
    }

    private void writeHistory(PltApprovalInstance instance, Long taskId, Long nodeId, String nodeName,
                              ApprovalAction action, Long operatorId, String operatorName, String opinion,
                              LocalDateTime actionTime, Integer stayMinutes) {
        PltApprovalHistory history = new PltApprovalHistory();
        history.setModuleCode(instance.getModuleCode());
        history.setInstanceId(instance.getId());
        history.setTaskId(taskId);
        history.setNodeId(nodeId);
        history.setNodeName(nodeName);
        history.setAction(action.name());
        history.setOperatorId(operatorId);
        history.setOperatorName(operatorName);
        history.setOpinion(opinion);
        history.setActionTime(actionTime);
        history.setStayMinutes(stayMinutes);
        pltApprovalHistoryMapper.insert(history);
    }

    private PltApprovalFlow findEnabledFlow(String bizType) {
        List<PltApprovalFlow> flows = pltApprovalFlowMapper.selectList(Wrappers.<PltApprovalFlow>lambdaQuery()
                .eq(PltApprovalFlow::getBizType, bizType)
                .eq(PltApprovalFlow::getStatus, FlowStatus.ENABLED.name())
                .orderByDesc(PltApprovalFlow::getId));
        return flows.isEmpty() ? null : flows.get(0);
    }

    private List<PltApprovalNode> listEnabledNodes(Long flowId) {
        return pltApprovalNodeMapper.selectList(Wrappers.<PltApprovalNode>lambdaQuery()
                .eq(PltApprovalNode::getFlowId, flowId)
                .eq(PltApprovalNode::getStatus, FlowStatus.ENABLED.name())
                .orderByAsc(PltApprovalNode::getNodeSeq)
                .orderByAsc(PltApprovalNode::getId));
    }

    /**
     * 退回策略解析：缺失或取值非法一律拒绝退回，不静默降级为退回上一节点。
     */
    private BackStrategy parseBackStrategy(String code) {
        if (!StringUtils.hasText(code)) {
            throw new BizException(ErrorCode.NODE_ORDER_INVALID, "节点未配置退回策略，退回操作被拒绝");
        }
        try {
            return BackStrategy.valueOf(code.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BizException(ErrorCode.NODE_ORDER_INVALID, "节点退回策略非法：" + code);
        }
    }

    private List<Long> delegatorIds(Long delegateeId) {
        LocalDate today = LocalDate.now();
        Set<Long> ids = new LinkedHashSet<>();
        for (PltApprovalDelegate delegate : pltApprovalDelegateMapper.selectList(
                Wrappers.<PltApprovalDelegate>lambdaQuery()
                        .eq(PltApprovalDelegate::getDelegateeId, delegateeId)
                        .eq(PltApprovalDelegate::getStatus, DelegateStatus.ENABLED.name())
                        .le(PltApprovalDelegate::getStartDate, today)
                        .ge(PltApprovalDelegate::getEndDate, today))) {
            ids.add(delegate.getDelegatorId());
        }
        return new ArrayList<>(ids);
    }

    private Map<Long, PltApprovalInstance> loadInstances(List<PltApprovalTask> tasks) {
        Set<Long> instanceIds = new LinkedHashSet<>();
        for (PltApprovalTask task : tasks) {
            instanceIds.add(task.getInstanceId());
        }
        if (instanceIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, PltApprovalInstance> instances = new HashMap<>();
        for (PltApprovalInstance instance : pltApprovalInstanceMapper.selectBatchIds(instanceIds)) {
            instances.put(instance.getId(), instance);
        }
        return instances;
    }

    private void copyInstance(PltApprovalInstance instance, InstanceVO vo) {
        vo.setId(instance.getId());
        vo.setModuleCode(instance.getModuleCode());
        vo.setInstanceNo(instance.getInstanceNo());
        vo.setFlowId(instance.getFlowId());
        vo.setFlowName(instance.getFlowName());
        vo.setBizType(instance.getBizType());
        vo.setBizId(instance.getBizId());
        vo.setBizNo(instance.getBizNo());
        vo.setTitle(instance.getTitle());
        vo.setUrgency(instance.getUrgency());
        vo.setSubmitUserId(instance.getSubmitUserId());
        vo.setSubmitUserName(instance.getSubmitUserName());
        vo.setSubmitTime(instance.getSubmitTime());
        vo.setCurrentNodeId(instance.getCurrentNodeId());
        vo.setCurrentNodeName(instance.getCurrentNodeName());
        vo.setStatus(instance.getStatus());
        vo.setTimeoutCount(instance.getTimeoutCount());
        vo.setDeadline(instance.getDeadline());
        vo.setFinishTime(instance.getFinishTime());
        vo.setVersion(instance.getVersion());
    }

    private InstanceVO toVO(PltApprovalInstance instance) {
        InstanceVO vo = new InstanceVO();
        copyInstance(instance, vo);
        return vo;
    }

    private TaskVO toVO(PltApprovalTask task, PltApprovalInstance instance) {
        TaskVO vo = new TaskVO();
        vo.setId(task.getId());
        vo.setModuleCode(task.getModuleCode());
        vo.setInstanceId(task.getInstanceId());
        vo.setInstanceNo(instance == null ? null : instance.getInstanceNo());
        vo.setTitle(instance == null ? null : instance.getTitle());
        vo.setBizType(instance == null ? null : instance.getBizType());
        vo.setBizNo(instance == null ? null : instance.getBizNo());
        vo.setNodeId(task.getNodeId());
        vo.setNodeName(task.getNodeName());
        vo.setNodeSeq(task.getNodeSeq());
        vo.setApproverId(task.getApproverId());
        vo.setApproverName(task.getApproverName());
        vo.setUrgency(task.getUrgency());
        vo.setStatus(task.getStatus());
        vo.setStartTime(task.getStartTime());
        vo.setEndTime(task.getEndTime());
        vo.setDeadline(task.getDeadline());
        vo.setStayMinutes(task.getStayMinutes());
        vo.setOpinion(task.getOpinion());
        vo.setVersion(task.getVersion());
        return vo;
    }

    private HistoryVO toVO(PltApprovalHistory history) {
        HistoryVO vo = new HistoryVO();
        vo.setId(history.getId());
        vo.setInstanceId(history.getInstanceId());
        vo.setTaskId(history.getTaskId());
        vo.setNodeId(history.getNodeId());
        vo.setNodeName(history.getNodeName());
        vo.setAction(history.getAction());
        vo.setOperatorId(history.getOperatorId());
        vo.setOperatorName(history.getOperatorName());
        vo.setOpinion(history.getOpinion());
        vo.setActionTime(history.getActionTime());
        vo.setStayMinutes(history.getStayMinutes());
        return vo;
    }

    private PltApprovalTask requirePendingTask(Long taskId) {
        PltApprovalTask task = taskId == null ? null : pltApprovalTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException(ErrorCode.TASK_NOT_FOUND);
        }
        if (!TaskStatus.PENDING.name().equals(task.getStatus())) {
            throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
        }
        return task;
    }

    private PltApprovalInstance requireInstance(Long instanceId) {
        PltApprovalInstance instance = instanceId == null ? null : pltApprovalInstanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new BizException(ErrorCode.APPROVAL_INSTANCE_NOT_FOUND);
        }
        return instance;
    }

    private Long requireUser() {
        Long userId = UserContextHolder.get();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHENTICATED);
        }
        return userId;
    }

    private String loadUserName(Long userId) {
        SysUser user = userId == null ? null : sysUserMapper.selectById(userId);
        return user == null ? null : user.getRealName();
    }

    private boolean containsUser(String ccUserIds, Long userId) {
        if (!StringUtils.hasText(ccUserIds)) {
            return false;
        }
        for (String item : ccUserIds.split(",")) {
            if (item.trim().equals(String.valueOf(userId))) {
                return true;
            }
        }
        return false;
    }

    private String resolveTargetModule(String requestedModuleCode) {
        if (!StringUtils.hasText(requestedModuleCode)) {
            return ModuleScope.current();
        }
        return requestedModuleCode.trim().toUpperCase(Locale.ROOT);
    }

    private String generateInstanceNo() {
        return "AP" + com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
    }

    private Integer stayMinutes(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return null;
        }
        return (int) Duration.between(start, end).toMinutes();
    }

    private long pageNum(Integer value) {
        return value == null || value < 1 ? DEFAULT_PAGE_NUM : value;
    }

    private long pageSize(Integer value) {
        return value == null || value < 1 ? DEFAULT_PAGE_SIZE : value;
    }

    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
