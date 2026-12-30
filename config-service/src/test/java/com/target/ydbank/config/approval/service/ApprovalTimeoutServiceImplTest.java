package com.target.ydbank.config.approval.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.config.approval.dto.TimeoutStatVO;
import com.target.ydbank.config.approval.entity.PltApprovalHistory;
import com.target.ydbank.config.approval.entity.PltApprovalInstance;
import com.target.ydbank.config.approval.entity.PltApprovalNode;
import com.target.ydbank.config.approval.entity.PltApprovalTask;
import com.target.ydbank.config.approval.mapper.PltApprovalHistoryMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalInstanceMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalTaskMapper;
import com.target.ydbank.config.approval.support.ApprovalSnapshotSupport;
import com.target.ydbank.iam.core.ModuleContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 审批超时单元测试：覆盖每日扫描、四种超时策略与超时次数累计。
 */
@ExtendWith(MockitoExtension.class)
class ApprovalTimeoutServiceImplTest {

    private static final String MODULE_PRODUCT = "PRODUCT";

    private static final Long INSTANCE_ID = 10L;

    private static final Long TASK_ID = 1L;

    private static final Long NODE_ID = 100L;

    private static final Long APPROVER_ID = 2L;

    @Mock
    private PltApprovalInstanceMapper pltApprovalInstanceMapper;

    @Mock
    private PltApprovalTaskMapper pltApprovalTaskMapper;

    @Mock
    private PltApprovalHistoryMapper pltApprovalHistoryMapper;

    private ApprovalSnapshotSupport snapshotSupport;

    private ApprovalTimeoutServiceImpl timeoutService;

    @BeforeEach
    void setUp() {
        snapshotSupport = new ApprovalSnapshotSupport(new ObjectMapper());
        timeoutService = new ApprovalTimeoutServiceImpl(pltApprovalInstanceMapper, pltApprovalTaskMapper,
                pltApprovalHistoryMapper, snapshotSupport);
        ModuleContext.set(MODULE_PRODUCT);
    }

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
    }

    @Test
    @DisplayName("提醒策略：写提醒留痕，任务保持待审批")
    void remindStrategyShouldKeepTaskPending() {
        prepareOverdue("REMIND");

        int handled = timeoutService.scan();

        assertEquals(1, handled);
        verify(pltApprovalInstanceMapper).incrementTimeoutCount(INSTANCE_ID, null);
        ArgumentCaptor<PltApprovalHistory> captor = ArgumentCaptor.forClass(PltApprovalHistory.class);
        verify(pltApprovalHistoryMapper).insert(captor.capture());
        assertEquals("REMIND", captor.getValue().getAction());
        verify(pltApprovalTaskMapper, never()).casFinish(any(), anyString(), anyString(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("退回提交人策略：任务与实例置审批超时退回")
    void backSubmitterStrategyShouldTimeoutReturn() {
        prepareOverdue("BACK_SUBMITTER");
        when(pltApprovalTaskMapper.casFinish(eq(TASK_ID), eq("PENDING"), eq("TIMEOUT_RETURNED"), any(), any(),
                any(), any())).thenReturn(1);
        when(pltApprovalInstanceMapper.casUpdateStatus(eq(INSTANCE_ID), eq("APPROVING"),
                eq("TIMEOUT_RETURNED"), any(), any())).thenReturn(1);

        timeoutService.scan();

        verify(pltApprovalInstanceMapper).casUpdateStatus(eq(INSTANCE_ID), eq("APPROVING"),
                eq("TIMEOUT_RETURNED"), any(), any());
        ArgumentCaptor<PltApprovalHistory> captor = ArgumentCaptor.forClass(PltApprovalHistory.class);
        verify(pltApprovalHistoryMapper).insert(captor.capture());
        assertEquals("TIMEOUT_RETURN", captor.getValue().getAction());
    }

    @Test
    @DisplayName("终止策略：实例置已终止并关闭在途任务")
    void terminateStrategyShouldTerminateInstance() {
        prepareOverdue("TERMINATE");
        when(pltApprovalInstanceMapper.casUpdateStatus(eq(INSTANCE_ID), eq("APPROVING"),
                eq("TERMINATED"), any(), any())).thenReturn(1);

        timeoutService.scan();

        verify(pltApprovalInstanceMapper).casUpdateStatus(eq(INSTANCE_ID), eq("APPROVING"),
                eq("TERMINATED"), any(), any());
        verify(pltApprovalTaskMapper).returnPendingByInstance(INSTANCE_ID, null);
        ArgumentCaptor<PltApprovalHistory> captor = ArgumentCaptor.forClass(PltApprovalHistory.class);
        verify(pltApprovalHistoryMapper).insert(captor.capture());
        assertEquals("TERMINATE", captor.getValue().getAction());
    }

    @Test
    @DisplayName("上升上级策略：转办至上一节点已通过的审批人")
    void escalateStrategyShouldTransferToPreviousApprover() {
        prepareOverdue("ESCALATE", 2);
        when(pltApprovalTaskMapper.selectByInstance(INSTANCE_ID)).thenReturn(List.of(
                previousTask(9L, "上级审批人"), currentTask("ESCALATE", 2)));
        when(pltApprovalTaskMapper.transfer(eq(TASK_ID), eq(APPROVER_ID), eq(9L), eq("上级审批人"), any()))
                .thenReturn(1);

        timeoutService.scan();

        verify(pltApprovalTaskMapper).transfer(TASK_ID, APPROVER_ID, 9L, "上级审批人", null);
        ArgumentCaptor<PltApprovalHistory> captor = ArgumentCaptor.forClass(PltApprovalHistory.class);
        verify(pltApprovalHistoryMapper, org.mockito.Mockito.times(2)).insert(captor.capture());
        assertEquals("TRANSFER", captor.getAllValues().get(1).getAction());
    }

    @Test
    @DisplayName("超时统计返回总量与按审批人明细")
    void statisticsShouldReturnTotalAndItems() {
        when(pltApprovalTaskMapper.selectCount(any())).thenReturn(3L);
        when(pltApprovalTaskMapper.timeoutStatsByApprover()).thenReturn(List.of());

        TimeoutStatVO stat = timeoutService.statistics(null);

        assertEquals(3L, stat.getTotal());
        assertEquals(0, stat.getItems().size());
    }

    private void prepareOverdue(String timeoutStrategy) {
        prepareOverdue(timeoutStrategy, 1);
    }

    private void prepareOverdue(String timeoutStrategy, int nodeSeq) {
        when(pltApprovalTaskMapper.selectOverdue(any())).thenReturn(List.of(currentTask(timeoutStrategy, nodeSeq)));
        when(pltApprovalInstanceMapper.selectById(INSTANCE_ID)).thenReturn(instance(timeoutStrategy));
    }

    private PltApprovalInstance instance(String timeoutStrategy) {
        PltApprovalNode node = new PltApprovalNode();
        node.setId(NODE_ID);
        node.setNodeName("初审");
        node.setNodeSeq(1);
        node.setResolverType("SPECIFIED");
        node.setApproverId(APPROVER_ID);
        node.setTimeoutStrategy(timeoutStrategy);
        PltApprovalInstance instance = new PltApprovalInstance();
        instance.setId(INSTANCE_ID);
        instance.setModuleCode(MODULE_PRODUCT);
        instance.setStatus("APPROVING");
        instance.setNodeSnapshot(snapshotSupport.write(List.of(node)));
        return instance;
    }

    private PltApprovalTask currentTask(String timeoutStrategy, int nodeSeq) {
        PltApprovalTask task = new PltApprovalTask();
        task.setId(TASK_ID);
        task.setModuleCode(MODULE_PRODUCT);
        task.setInstanceId(INSTANCE_ID);
        task.setNodeId(NODE_ID);
        task.setNodeName("初审");
        task.setNodeSeq(nodeSeq);
        task.setApproverId(APPROVER_ID);
        task.setStatus("PENDING");
        task.setStartTime(LocalDateTime.now().minusDays(3));
        task.setDeadline(LocalDateTime.now().minusDays(1));
        return task;
    }

    private PltApprovalTask previousTask(Long approverId, String approverName) {
        PltApprovalTask task = new PltApprovalTask();
        task.setId(0L);
        task.setInstanceId(INSTANCE_ID);
        task.setNodeId(99L);
        task.setNodeSeq(1);
        task.setApproverId(approverId);
        task.setApproverName(approverName);
        task.setStatus("APPROVED");
        return task;
    }
}
