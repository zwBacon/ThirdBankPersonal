package com.target.ydbank.config.approval.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.config.approval.dto.NodeSnapshotDTO;
import com.target.ydbank.config.approval.dto.TimeoutStatItemVO;
import com.target.ydbank.config.approval.dto.TimeoutStatVO;
import com.target.ydbank.config.approval.entity.PltApprovalHistory;
import com.target.ydbank.config.approval.entity.PltApprovalInstance;
import com.target.ydbank.config.approval.entity.PltApprovalTask;
import com.target.ydbank.config.approval.enums.ApprovalAction;
import com.target.ydbank.config.approval.enums.InstanceStatus;
import com.target.ydbank.config.approval.enums.TaskStatus;
import com.target.ydbank.config.approval.enums.TimeoutStrategy;
import com.target.ydbank.config.approval.mapper.PltApprovalHistoryMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalInstanceMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalTaskMapper;
import com.target.ydbank.config.approval.support.ApprovalSnapshotSupport;
import com.target.ydbank.config.support.ModuleScope;
import com.target.ydbank.iam.core.DataScopeInterceptor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 审批超时实现。
 * <p>
 * 依据《平台能力》10.2：每日 08:00 扫描超时任务，按节点超时策略执行；
 * 超时、退回、终止均写入审批历史；每次命中递增实例累计超时次数，供 R-019 重提升级使用。
 */
@Service
public class ApprovalTimeoutServiceImpl implements ApprovalTimeoutService {

    private final PltApprovalInstanceMapper pltApprovalInstanceMapper;

    private final PltApprovalTaskMapper pltApprovalTaskMapper;

    private final PltApprovalHistoryMapper pltApprovalHistoryMapper;

    private final ApprovalSnapshotSupport approvalSnapshotSupport;

    public ApprovalTimeoutServiceImpl(PltApprovalInstanceMapper pltApprovalInstanceMapper,
                                      PltApprovalTaskMapper pltApprovalTaskMapper,
                                      PltApprovalHistoryMapper pltApprovalHistoryMapper,
                                      ApprovalSnapshotSupport approvalSnapshotSupport) {
        this.pltApprovalInstanceMapper = pltApprovalInstanceMapper;
        this.pltApprovalTaskMapper = pltApprovalTaskMapper;
        this.pltApprovalHistoryMapper = pltApprovalHistoryMapper;
        this.approvalSnapshotSupport = approvalSnapshotSupport;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int scan() {
        LocalDateTime now = LocalDateTime.now();
        List<PltApprovalTask> overdue = DataScopeInterceptor.callBypassed(
                () -> pltApprovalTaskMapper.selectOverdue(now));
        int handled = 0;
        for (PltApprovalTask task : overdue) {
            ModuleScope.inModule(task.getModuleCode(), () -> {
                handleOverdue(task, now);
                return null;
            });
            handled++;
        }
        return handled;
    }

    @Override
    public TimeoutStatVO statistics(String moduleCode) {
        String module = ModuleScope.resolve(moduleCode);
        return ModuleScope.inModule(module, () -> {
            TimeoutStatVO vo = new TimeoutStatVO();
            vo.setTotal(pltApprovalTaskMapper.selectCount(Wrappers.<PltApprovalTask>lambdaQuery()
                    .eq(PltApprovalTask::getStatus, TaskStatus.TIMEOUT_RETURNED.name())));
            List<TimeoutStatItemVO> items = pltApprovalTaskMapper.timeoutStatsByApprover();
            vo.setItems(items);
            return vo;
        });
    }

    /**
     * 单条超时任务处理：实例须仍在审批中，策略取节点快照配置。
     */
    private void handleOverdue(PltApprovalTask task, LocalDateTime now) {
        PltApprovalInstance instance = pltApprovalInstanceMapper.selectById(task.getInstanceId());
        if (instance == null || !InstanceStatus.APPROVING.name().equals(instance.getStatus())) {
            return;
        }
        NodeSnapshotDTO node = approvalSnapshotSupport.findNode(instance, task.getNodeId());
        TimeoutStrategy strategy = TimeoutStrategy.fromCode(node == null ? null : node.getTimeoutStrategy());
        pltApprovalInstanceMapper.incrementTimeoutCount(instance.getId(), null);
        switch (strategy) {
            case REMIND, REMIND_BACK -> writeHistory(instance, task, ApprovalAction.REMIND, "超时提醒", now);
            case ESCALATE -> escalate(instance, task, now);
            case BACK_SUBMITTER -> returnToSubmitter(instance, task, now);
            case TERMINATE -> terminateByTimeout(instance, task, now);
            default -> {
                // 未知策略按提醒处理
                writeHistory(instance, task, ApprovalAction.REMIND, "超时提醒", now);
            }
        }
    }

    /**
     * 上升上级：提醒并转办至上一节点已通过的审批人，无上一节点时仅提醒。
     */
    private void escalate(PltApprovalInstance instance, PltApprovalTask task, LocalDateTime now) {
        writeHistory(instance, task, ApprovalAction.REMIND, "超时提醒", now);
        PltApprovalTask previous = null;
        for (PltApprovalTask item : pltApprovalTaskMapper.selectByInstance(instance.getId())) {
            if (!TaskStatus.APPROVED.name().equals(item.getStatus())
                    || item.getNodeSeq() == null || task.getNodeSeq() == null
                    || item.getNodeSeq() >= task.getNodeSeq()) {
                continue;
            }
            if (previous == null || item.getNodeSeq() > previous.getNodeSeq()) {
                previous = item;
            }
        }
        if (previous == null || previous.getApproverId() == null) {
            return;
        }
        if (pltApprovalTaskMapper.transfer(task.getId(), task.getApproverId(), previous.getApproverId(),
                previous.getApproverName(), null) == 0) {
            throw new com.target.ydbank.iam.core.BizException(
                    com.target.ydbank.iam.core.ErrorCode.APPROVAL_STATE_CONFLICT);
        }
        writeHistory(instance, task, ApprovalAction.TRANSFER, "超时上升上级", now);
    }

    /**
     * 退回提交人：任务与实例置审批超时退回，需手动重新提交。
     */
    private void returnToSubmitter(PltApprovalInstance instance, PltApprovalTask task, LocalDateTime now) {
        Integer stayMinutes = stayMinutes(task.getStartTime(), now);
        if (pltApprovalTaskMapper.casFinish(task.getId(), TaskStatus.PENDING.name(),
                TaskStatus.TIMEOUT_RETURNED.name(), "超时退回提交人", now, stayMinutes, null) == 0) {
            return;
        }
        pltApprovalTaskMapper.returnPendingByInstance(instance.getId(), null);
        pltApprovalInstanceMapper.casUpdateStatus(instance.getId(), InstanceStatus.APPROVING.name(),
                InstanceStatus.TIMEOUT_RETURNED.name(), now, null);
        writeHistory(instance, task, ApprovalAction.TIMEOUT_RETURN, "超时退回提交人", now);
    }

    /**
     * 终止流程：实例置已终止并关闭其余在途任务。
     */
    private void terminateByTimeout(PltApprovalInstance instance, PltApprovalTask task, LocalDateTime now) {
        if (pltApprovalInstanceMapper.casUpdateStatus(instance.getId(), InstanceStatus.APPROVING.name(),
                InstanceStatus.TERMINATED.name(), now, null) == 0) {
            return;
        }
        pltApprovalTaskMapper.returnPendingByInstance(instance.getId(), null);
        writeHistory(instance, task, ApprovalAction.TERMINATE, "超时终止流程", now);
    }

    private void writeHistory(PltApprovalInstance instance, PltApprovalTask task, ApprovalAction action,
                              String opinion, LocalDateTime now) {
        PltApprovalHistory history = new PltApprovalHistory();
        history.setModuleCode(instance.getModuleCode());
        history.setInstanceId(instance.getId());
        history.setTaskId(task.getId());
        history.setNodeId(task.getNodeId());
        history.setNodeName(task.getNodeName());
        history.setAction(action.name());
        history.setOpinion(opinion);
        history.setActionTime(now);
        history.setStayMinutes(stayMinutes(task.getStartTime(), now));
        pltApprovalHistoryMapper.insert(history);
    }

    private Integer stayMinutes(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return null;
        }
        return (int) Duration.between(start, end).toMinutes();
    }
}
