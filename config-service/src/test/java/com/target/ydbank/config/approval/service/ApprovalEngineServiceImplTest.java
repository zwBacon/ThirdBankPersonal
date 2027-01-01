package com.target.ydbank.config.approval.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.config.approval.dto.ApproveDTO;
import com.target.ydbank.config.approval.dto.ReturnDTO;
import com.target.ydbank.config.approval.dto.SubmitDTO;
import com.target.ydbank.config.approval.entity.PltApprovalFlow;
import com.target.ydbank.config.approval.entity.PltApprovalInstance;
import com.target.ydbank.config.approval.entity.PltApprovalNode;
import com.target.ydbank.config.approval.entity.PltApprovalTask;
import com.target.ydbank.config.approval.mapper.PltApprovalDelegateMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalFlowMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalHistoryMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalInstanceMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalNodeMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalTaskMapper;
import com.target.ydbank.config.approval.support.ApprovalSnapshotSupport;
import com.target.ydbank.config.org.entity.SysUser;
import com.target.ydbank.config.org.mapper.SysUserMapper;
import com.target.ydbank.config.platform.service.PlatformCalendarService;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.ModuleContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 审批引擎单元测试，覆盖 R-016（节点快照）、R-017（无模板置待审批）、R-018（模块工作日）、
 * R-019（连续超时重提升级）、R-034（状态条件更新）、R-035（幂等键）。
 */
@ExtendWith(MockitoExtension.class)
class ApprovalEngineServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-engine-001";

    private static final String MODULE_PRODUCT = "PRODUCT";

    private static final String BIZ_TYPE = "PRODUCT_CREATE";

    private static final Long SUBMIT_USER = 1L;

    private static final Long FIRST_APPROVER = 2L;

    private static final Long SECOND_APPROVER = 3L;

    @Mock
    private PltApprovalFlowMapper pltApprovalFlowMapper;

    @Mock
    private PltApprovalNodeMapper pltApprovalNodeMapper;

    @Mock
    private PltApprovalInstanceMapper pltApprovalInstanceMapper;

    @Mock
    private PltApprovalTaskMapper pltApprovalTaskMapper;

    @Mock
    private PltApprovalHistoryMapper pltApprovalHistoryMapper;

    @Mock
    private PltApprovalDelegateMapper pltApprovalDelegateMapper;

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private PlatformCalendarService platformCalendarService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ApprovalSnapshotSupport snapshotSupport;

    private ApprovalEngineServiceImpl engineService;

    @BeforeEach
    void setUp() {
        snapshotSupport = new ApprovalSnapshotSupport(new ObjectMapper());
        engineService = new ApprovalEngineServiceImpl(pltApprovalFlowMapper, pltApprovalNodeMapper,
                pltApprovalInstanceMapper, pltApprovalTaskMapper, pltApprovalHistoryMapper,
                pltApprovalDelegateMapper, sysUserMapper, platformCalendarService, redisTemplate, snapshotSupport);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        lenient().when(platformCalendarService.isWorkday(any(LocalDate.class))).thenReturn(true);
        ModuleContext.set(MODULE_PRODUCT);
        UserContextHolder.set(SUBMIT_USER);
    }

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("R-016 提交时快照节点配置并生成首节点任务")
    void submitShouldSnapshotNodesAndCreateFirstTask() {
        when(pltApprovalFlowMapper.selectList(any())).thenReturn(List.of(flow()));
        when(pltApprovalNodeMapper.selectList(any()))
                .thenReturn(List.of(node(100L, "初审", 1, FIRST_APPROVER, 0)));
        when(sysUserMapper.selectById(SUBMIT_USER)).thenReturn(user(SUBMIT_USER, "提交人"));
        when(sysUserMapper.selectById(FIRST_APPROVER)).thenReturn(user(FIRST_APPROVER, "审批人甲"));
        when(pltApprovalInstanceMapper.selectLatestByBiz(BIZ_TYPE, "1001")).thenReturn(null);
        when(platformCalendarService.isWorkday(any(LocalDate.class))).thenReturn(true);

        String instanceNo = engineService.submit(submitDTO("NORMAL"), IDEMPOTENT_KEY);

        assertTrue(instanceNo.startsWith("AP"), "实例编号由后端生成");
        ArgumentCaptor<PltApprovalInstance> captor = ArgumentCaptor.forClass(PltApprovalInstance.class);
        verify(pltApprovalInstanceMapper).insert(captor.capture());
        PltApprovalInstance saved = captor.getValue();
        assertEquals("APPROVING", saved.getStatus());
        assertEquals("产品A-审批", saved.getTitle(), "标题按固定前缀替换 bizTitle 并拼接后缀");
        assertTrue(saved.getNodeSnapshot().contains("初审"), "节点配置提交时固化");
        assertEquals(MODULE_PRODUCT, saved.getModuleCode());

        ArgumentCaptor<PltApprovalTask> taskCaptor = ArgumentCaptor.forClass(PltApprovalTask.class);
        verify(pltApprovalTaskMapper).insert(taskCaptor.capture());
        assertEquals(FIRST_APPROVER, taskCaptor.getValue().getApproverId());
        assertEquals("PENDING", taskCaptor.getValue().getStatus());
        assertTrue(taskCaptor.getValue().getDeadline().isAfter(LocalDateTime.now()), "任务时限按工作日推算");
    }

    @Test
    @DisplayName("R-017 无可用模板时实例置待审批且不生成任务")
    void submitShouldKeepPendingWhenNoEnabledFlow() {
        when(pltApprovalFlowMapper.selectList(any())).thenReturn(List.of());
        when(pltApprovalInstanceMapper.selectLatestByBiz(BIZ_TYPE, "1001")).thenReturn(null);
        when(platformCalendarService.isWorkday(any(LocalDate.class))).thenReturn(true);

        engineService.submit(submitDTO("NORMAL"), IDEMPOTENT_KEY);

        ArgumentCaptor<PltApprovalInstance> captor = ArgumentCaptor.forClass(PltApprovalInstance.class);
        verify(pltApprovalInstanceMapper).insert(captor.capture());
        assertEquals("PENDING_SUBMIT", captor.getValue().getStatus());
        verify(pltApprovalTaskMapper, never()).insert(any(PltApprovalTask.class));
    }

    @Test
    @DisplayName("R-019 同一业务最近实例连续两次超时，重提自动升为紧急")
    void submitShouldEscalateUrgencyAfterTwoTimeouts() {
        PltApprovalInstance latest = new PltApprovalInstance();
        latest.setTimeoutCount(2);
        when(pltApprovalFlowMapper.selectList(any())).thenReturn(List.of());
        when(pltApprovalInstanceMapper.selectLatestByBiz(BIZ_TYPE, "1001")).thenReturn(latest);
        when(platformCalendarService.isWorkday(any(LocalDate.class))).thenReturn(true);

        engineService.submit(submitDTO("NORMAL"), IDEMPOTENT_KEY);

        ArgumentCaptor<PltApprovalInstance> captor = ArgumentCaptor.forClass(PltApprovalInstance.class);
        verify(pltApprovalInstanceMapper).insert(captor.capture());
        assertEquals("URGENT", captor.getValue().getUrgency());
    }

    @Test
    @DisplayName("R-018 日历缺失时退化为自然日推算时限")
    void submitShouldFallbackToNaturalDaysWhenCalendarMissing() {
        when(pltApprovalFlowMapper.selectList(any())).thenReturn(List.of());
        when(pltApprovalInstanceMapper.selectLatestByBiz(BIZ_TYPE, "1001")).thenReturn(null);
        when(platformCalendarService.isWorkday(any(LocalDate.class)))
                .thenThrow(new BizException(ErrorCode.WORK_DATE_NOT_FOUND));

        engineService.submit(submitDTO("NORMAL"), IDEMPOTENT_KEY);

        ArgumentCaptor<PltApprovalInstance> captor = ArgumentCaptor.forClass(PltApprovalInstance.class);
        verify(pltApprovalInstanceMapper).insert(captor.capture());
        assertEquals(LocalDate.now().plusDays(7), captor.getValue().getDeadline().toLocalDate(),
                "普通级流程 7 个工作日，日历缺失按 7 个自然日退化");
    }

    @Test
    @DisplayName("R-035 重复幂等键拒绝提交")
    void submitShouldRejectDuplicatedIdempotentKey() {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> engineService.submit(submitDTO("NORMAL"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.IDEMPOTENT_CONFLICT.getCode(), exception.getCode());
        verify(pltApprovalInstanceMapper, never()).insert(any(PltApprovalInstance.class));
    }

    @Test
    @DisplayName("R-034 审批通过后按快照推进到下一节点")
    void approveShouldAdvanceToNextNode() {
        UserContextHolder.set(FIRST_APPROVER);
        PltApprovalInstance instance = instance(List.of(
                node(100L, "初审", 1, FIRST_APPROVER, 0),
                node(101L, "复审", 2, SECOND_APPROVER, 0)));
        PltApprovalTask task = task(1L, 100L, 1, FIRST_APPROVER);
        when(pltApprovalTaskMapper.selectById(1L)).thenReturn(task);
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(FIRST_APPROVER)).thenReturn(user(FIRST_APPROVER, "审批人甲"));
        when(sysUserMapper.selectById(SECOND_APPROVER)).thenReturn(user(SECOND_APPROVER, "审批人乙"));
        when(pltApprovalTaskMapper.casFinish(eq(1L), eq("PENDING"), eq("APPROVED"), any(), any(), any(), any()))
                .thenReturn(1);
        when(pltApprovalInstanceMapper.advanceNode(eq(10L), eq("APPROVING"), eq("APPROVING"), eq(101L),
                eq("复审"), any(), any())).thenReturn(1);

        engineService.approve(1L, approveDTO("同意"), IDEMPOTENT_KEY);

        verify(pltApprovalInstanceMapper).advanceNode(eq(10L), eq("APPROVING"), eq("APPROVING"), eq(101L),
                eq("复审"), any(), any());
        ArgumentCaptor<PltApprovalTask> captor = ArgumentCaptor.forClass(PltApprovalTask.class);
        verify(pltApprovalTaskMapper).insert(captor.capture());
        assertEquals(SECOND_APPROVER, captor.getValue().getApproverId());
        assertEquals(101L, captor.getValue().getNodeId().longValue());
    }

    @Test
    @DisplayName("R-034 终审通过后实例置已通过")
    void approveAtLastNodeShouldFinishInstance() {
        UserContextHolder.set(FIRST_APPROVER);
        PltApprovalInstance instance = instance(List.of(node(100L, "终审", 1, FIRST_APPROVER, 0)));
        when(pltApprovalTaskMapper.selectById(1L)).thenReturn(task(1L, 100L, 1, FIRST_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(FIRST_APPROVER)).thenReturn(user(FIRST_APPROVER, "审批人甲"));
        when(pltApprovalTaskMapper.casFinish(eq(1L), eq("PENDING"), eq("APPROVED"), any(), any(), any(), any()))
                .thenReturn(1);
        when(pltApprovalInstanceMapper.casUpdateStatus(eq(10L), eq("APPROVING"), eq("APPROVED"), any(), any()))
                .thenReturn(1);

        engineService.approve(1L, approveDTO("同意"), IDEMPOTENT_KEY);

        verify(pltApprovalInstanceMapper).casUpdateStatus(eq(10L), eq("APPROVING"), eq("APPROVED"), any(), any());
        verify(pltApprovalTaskMapper, never()).insert(any(PltApprovalTask.class));
    }

    @Test
    @DisplayName("R-034 并发重复审批时条件更新返回 0 即状态冲突")
    void approveShouldRejectConcurrentUpdate() {
        UserContextHolder.set(FIRST_APPROVER);
        PltApprovalInstance instance = instance(List.of(node(100L, "终审", 1, FIRST_APPROVER, 0)));
        when(pltApprovalTaskMapper.selectById(1L)).thenReturn(task(1L, 100L, 1, FIRST_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(FIRST_APPROVER)).thenReturn(user(FIRST_APPROVER, "审批人甲"));
        when(pltApprovalTaskMapper.casFinish(eq(1L), anyString(), anyString(), any(), any(), any(), any()))
                .thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> engineService.approve(1L, approveDTO("同意"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.APPROVAL_STATE_CONFLICT.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("节点审批意见必填但未填写时拒绝")
    void approveShouldRequireOpinion() {
        UserContextHolder.set(FIRST_APPROVER);
        PltApprovalInstance instance = instance(List.of(node(100L, "初审", 1, FIRST_APPROVER, 1)));
        when(pltApprovalTaskMapper.selectById(1L)).thenReturn(task(1L, 100L, 1, FIRST_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(FIRST_APPROVER)).thenReturn(user(FIRST_APPROVER, "审批人甲"));

        BizException exception = assertThrows(BizException.class,
                () -> engineService.approve(1L, new ApproveDTO(), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPINION_REQUIRED.getCode(), exception.getCode());
        verify(pltApprovalTaskMapper, never()).casFinish(any(), anyString(), anyString(), any(), any(), any(),
                any());
    }

    @Test
    @DisplayName("非审批人且无有效委托时无权处理任务")
    void approveShouldRejectUnrelatedUser() {
        UserContextHolder.set(5L);
        PltApprovalInstance instance = instance(List.of(node(100L, "初审", 1, FIRST_APPROVER, 0)));
        when(pltApprovalTaskMapper.selectById(1L)).thenReturn(task(1L, 100L, 1, FIRST_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(5L)).thenReturn(user(5L, "路人"));
        when(pltApprovalDelegateMapper.countEffective(eq(FIRST_APPROVER), eq(5L), eq(BIZ_TYPE), any()))
                .thenReturn(0L);

        BizException exception = assertThrows(BizException.class,
                () -> engineService.approve(1L, approveDTO("同意"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.TASK_NOT_ASSIGNED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("委托期内被委托人可代为审批")
    void approveShouldAllowEffectiveDelegate() {
        UserContextHolder.set(5L);
        PltApprovalInstance instance = instance(List.of(node(100L, "终审", 1, FIRST_APPROVER, 0)));
        when(pltApprovalTaskMapper.selectById(1L)).thenReturn(task(1L, 100L, 1, FIRST_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(5L)).thenReturn(user(5L, "被委托人"));
        when(pltApprovalDelegateMapper.countEffective(eq(FIRST_APPROVER), eq(5L), eq(BIZ_TYPE), any()))
                .thenReturn(1L);
        when(pltApprovalTaskMapper.casFinish(eq(1L), eq("PENDING"), eq("APPROVED"), any(), any(), any(), any()))
                .thenReturn(1);
        when(pltApprovalInstanceMapper.casUpdateStatus(eq(10L), eq("APPROVING"), eq("APPROVED"), any(), any()))
                .thenReturn(1);

        engineService.approve(1L, approveDTO("代为同意"), IDEMPOTENT_KEY);

        verify(pltApprovalTaskMapper).casFinish(eq(1L), eq("PENDING"), eq("APPROVED"), any(), any(), any(), any());
    }

    @Test
    @DisplayName("首节点没有上一节点，退回上一节点被拒绝且不改任务状态")
    void returnBackShouldRejectPrevNodeAtFirstNode() {
        UserContextHolder.set(FIRST_APPROVER);
        PltApprovalInstance instance = instance(List.of(node(100L, "初审", 1, FIRST_APPROVER, 0)));
        when(pltApprovalTaskMapper.selectById(1L)).thenReturn(task(1L, 100L, 1, FIRST_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(FIRST_APPROVER)).thenReturn(user(FIRST_APPROVER, "审批人甲"));

        BizException exception = assertThrows(BizException.class,
                () -> engineService.returnBack(1L, returnDTO("请补充要素"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.NODE_ORDER_INVALID.getCode(), exception.getCode());
        verify(pltApprovalTaskMapper, never()).casFinish(any(), anyString(), anyString(), any(), any(), any(), any());
        verify(pltApprovalInstanceMapper, never()).advanceNode(any(), anyString(), anyString(), any(), any(), any(),
                any());
    }

    @Test
    @DisplayName("非首节点退回上一节点，流转到前一节点并生成任务")
    void returnBackShouldMoveToPreviousNode() {
        UserContextHolder.set(SECOND_APPROVER);
        PltApprovalInstance instance = instance(List.of(
                node(100L, "初审", 1, FIRST_APPROVER, 0),
                node(101L, "复审", 2, SECOND_APPROVER, 0)));
        when(pltApprovalTaskMapper.selectById(2L)).thenReturn(task(2L, 101L, 2, SECOND_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(SECOND_APPROVER)).thenReturn(user(SECOND_APPROVER, "审批人乙"));
        when(sysUserMapper.selectById(FIRST_APPROVER)).thenReturn(user(FIRST_APPROVER, "审批人甲"));
        when(pltApprovalTaskMapper.casFinish(eq(2L), eq("PENDING"), eq("RETURNED"), any(), any(), any(), any()))
                .thenReturn(1);
        when(pltApprovalInstanceMapper.advanceNode(eq(10L), eq("APPROVING"), eq("APPROVING"), eq(100L),
                eq("初审"), any(), any())).thenReturn(1);

        engineService.returnBack(2L, returnDTO("退回补充要素"), IDEMPOTENT_KEY);

        verify(pltApprovalInstanceMapper).advanceNode(eq(10L), eq("APPROVING"), eq("APPROVING"), eq(100L),
                eq("初审"), any(), any());
        ArgumentCaptor<PltApprovalTask> captor = ArgumentCaptor.forClass(PltApprovalTask.class);
        verify(pltApprovalTaskMapper).insert(captor.capture());
        assertEquals(FIRST_APPROVER, captor.getValue().getApproverId());
    }

    @Test
    @DisplayName("退回指定节点只能选当前节点之前的节点")
    void returnBackShouldRejectLaterSpecifiedTarget() {
        UserContextHolder.set(SECOND_APPROVER);
        PltApprovalNode second = node(101L, "复审", 2, SECOND_APPROVER, 0);
        second.setBackStrategy("SPECIFIED_NODE");
        second.setBackTargetNodeCode("NODE_2");
        PltApprovalInstance instance = instance(List.of(node(100L, "初审", 1, FIRST_APPROVER, 0), second));
        when(pltApprovalTaskMapper.selectById(2L)).thenReturn(task(2L, 101L, 2, SECOND_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(SECOND_APPROVER)).thenReturn(user(SECOND_APPROVER, "审批人乙"));

        BizException exception = assertThrows(BizException.class,
                () -> engineService.returnBack(2L, returnDTO("退回自身"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.NODE_ORDER_INVALID.getCode(), exception.getCode());
        verify(pltApprovalTaskMapper, never()).casFinish(any(), anyString(), anyString(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("节点退回策略非法时拒绝退回，不降级为退回上一节点")
    void returnBackShouldRejectUnknownStrategy() {
        UserContextHolder.set(SECOND_APPROVER);
        PltApprovalNode second = node(101L, "复审", 2, SECOND_APPROVER, 0);
        second.setBackStrategy("BACK_ANY");
        PltApprovalInstance instance = instance(List.of(node(100L, "初审", 1, FIRST_APPROVER, 0), second));
        when(pltApprovalTaskMapper.selectById(2L)).thenReturn(task(2L, 101L, 2, SECOND_APPROVER));
        when(pltApprovalInstanceMapper.selectById(10L)).thenReturn(instance);
        lenient().when(sysUserMapper.selectById(SECOND_APPROVER)).thenReturn(user(SECOND_APPROVER, "审批人乙"));

        BizException exception = assertThrows(BizException.class,
                () -> engineService.returnBack(2L, returnDTO("退回补充要素"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.NODE_ORDER_INVALID.getCode(), exception.getCode());
        verify(pltApprovalTaskMapper, never()).casFinish(any(), anyString(), anyString(), any(), any(), any(), any());
    }

    private SubmitDTO submitDTO(String urgency) {
        SubmitDTO dto = new SubmitDTO();
        dto.setBizType(BIZ_TYPE);
        dto.setBizId("1001");
        dto.setBizNo("PRD-1001");
        dto.setBizTitle("产品A");
        dto.setUrgency(urgency);
        return dto;
    }

    private ApproveDTO approveDTO(String opinion) {
        ApproveDTO dto = new ApproveDTO();
        dto.setOpinion(opinion);
        return dto;
    }

    private ReturnDTO returnDTO(String opinion) {
        ReturnDTO dto = new ReturnDTO();
        dto.setOpinion(opinion);
        return dto;
    }

    private PltApprovalFlow flow() {
        PltApprovalFlow flow = new PltApprovalFlow();
        flow.setId(99L);
        flow.setModuleCode(MODULE_PRODUCT);
        flow.setFlowName("产品审批流");
        flow.setBizType(BIZ_TYPE);
        flow.setTitlePrefix("${bizTitle}-");
        flow.setTitleSuffix("审批");
        flow.setStatus("ENABLED");
        return flow;
    }

    private PltApprovalNode node(Long nodeId, String name, int seq, Long approverId, int opinionRequired) {
        PltApprovalNode node = new PltApprovalNode();
        node.setId(nodeId);
        node.setNodeCode("NODE_" + seq);
        node.setNodeName(name);
        node.setNodeSeq(seq);
        node.setResolverType("SPECIFIED");
        node.setApproverId(approverId);
        node.setOpinionRequired(opinionRequired);
        node.setBackStrategy("PREV_NODE");
        node.setTimeoutStrategy("REMIND_BACK");
        node.setStatus("ENABLED");
        return node;
    }

    private PltApprovalInstance instance(List<PltApprovalNode> nodes) {
        PltApprovalInstance instance = new PltApprovalInstance();
        instance.setId(10L);
        instance.setModuleCode(MODULE_PRODUCT);
        instance.setBizType(BIZ_TYPE);
        instance.setBizId("1001");
        instance.setStatus("APPROVING");
        instance.setUrgency("NORMAL");
        instance.setCurrentNodeId(nodes.get(0).getId());
        instance.setNodeSnapshot(snapshotSupport.write(nodes));
        instance.setDeadline(LocalDateTime.now().plusDays(5));
        instance.setVersion(0);
        return instance;
    }

    private PltApprovalTask task(Long taskId, Long nodeId, int seq, Long approverId) {
        PltApprovalTask task = new PltApprovalTask();
        task.setId(taskId);
        task.setModuleCode(MODULE_PRODUCT);
        task.setInstanceId(10L);
        task.setNodeId(nodeId);
        task.setNodeName("初审");
        task.setNodeSeq(seq);
        task.setApproverId(approverId);
        task.setStatus("PENDING");
        task.setStartTime(LocalDateTime.now().minusHours(2));
        return task;
    }

    private SysUser user(Long userId, String realName) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setRealName(realName);
        user.setStatus("ENABLED");
        return user;
    }
}
