package com.target.ydbank.config.approval.service;

import com.target.ydbank.config.approval.dto.FlowAddDTO;
import com.target.ydbank.config.approval.dto.FlowNodeSaveDTO;
import com.target.ydbank.config.approval.dto.NodeDTO;
import com.target.ydbank.config.approval.entity.PltApprovalFlow;
import com.target.ydbank.config.approval.entity.PltApprovalNode;
import com.target.ydbank.config.approval.mapper.PltApprovalFlowMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalNodeMapper;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 审批流模板单元测试，覆盖 R-014（固定三节点名称与顺序、至少一个节点）、R-015（启用唯一性）。
 */
@ExtendWith(MockitoExtension.class)
class ApprovalFlowServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-flow-001";

    private static final String MODULE_PRODUCT = "PRODUCT";

    private static final Long FLOW_ID = 900L;

    @Mock
    private PltApprovalFlowMapper pltApprovalFlowMapper;

    @Mock
    private PltApprovalNodeMapper pltApprovalNodeMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ApprovalFlowServiceImpl flowService;

    @BeforeEach
    void setUp() {
        flowService = new ApprovalFlowServiceImpl(pltApprovalFlowMapper, pltApprovalNodeMapper, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        ModuleContext.set(MODULE_PRODUCT);
    }

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
    }

    @Test
    @DisplayName("R-014 新增模板自动生成固定三节点：初审 → 复审 → 终审")
    void addShouldCreateFixedNodes() {
        FlowAddDTO dto = new FlowAddDTO();
        dto.setFlowName("产品审批流");
        dto.setBizType("PRODUCT_CREATE");

        flowService.add(dto, IDEMPOTENT_KEY);

        ArgumentCaptor<PltApprovalFlow> flowCaptor = ArgumentCaptor.forClass(PltApprovalFlow.class);
        verify(pltApprovalFlowMapper).insert(flowCaptor.capture());
        assertEquals("DISABLED", flowCaptor.getValue().getStatus(), "新增模板默认停用");
        assertEquals("${bizTitle}-", flowCaptor.getValue().getTitlePrefix());
        assertEquals(MODULE_PRODUCT, flowCaptor.getValue().getModuleCode());

        ArgumentCaptor<PltApprovalNode> nodeCaptor = ArgumentCaptor.forClass(PltApprovalNode.class);
        verify(pltApprovalNodeMapper, times(3)).insert(nodeCaptor.capture());
        List<PltApprovalNode> nodes = nodeCaptor.getAllValues();
        assertEquals(List.of("初审", "复审", "终审"), nodes.stream().map(PltApprovalNode::getNodeName).toList());
        assertEquals(List.of(1, 2, 3), nodes.stream().map(PltApprovalNode::getNodeSeq).toList());
        assertEquals(List.of("INIT_APPROVE_1", "INIT_APPROVE_2", "INIT_FINAL"),
                nodes.stream().map(PltApprovalNode::getNodeCode).toList());
    }

    @Test
    @DisplayName("R-015 同业务类型已存在启用模板时启用失败")
    void enableShouldRejectDuplicatedEnabledFlow() {
        when(pltApprovalFlowMapper.selectById(FLOW_ID)).thenReturn(flow("DISABLED", "PRODUCT_CREATE"));
        when(pltApprovalNodeMapper.selectList(any())).thenReturn(List.of(node("INIT_FINAL", "终审", 1)));
        when(pltApprovalFlowMapper.countEnabledByBizType("PRODUCT_CREATE", FLOW_ID)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> flowService.enable(FLOW_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.FLOW_ALREADY_ENABLED.getCode(), exception.getCode());
        verify(pltApprovalFlowMapper, never()).casUpdateStatus(any(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("R-015 无其他启用模板时以条件更新启用")
    void enableShouldUseCasUpdate() {
        when(pltApprovalFlowMapper.selectById(FLOW_ID)).thenReturn(flow("DISABLED", "PRODUCT_CREATE"));
        when(pltApprovalNodeMapper.selectList(any())).thenReturn(List.of(node("INIT_FINAL", "终审", 1)));
        when(pltApprovalFlowMapper.countEnabledByBizType("PRODUCT_CREATE", FLOW_ID)).thenReturn(0L);
        when(pltApprovalFlowMapper.casUpdateStatus(any(), anyString(), anyString(), any())).thenReturn(1);

        flowService.enable(FLOW_ID, IDEMPOTENT_KEY);

        verify(pltApprovalFlowMapper).casUpdateStatus(FLOW_ID, "DISABLED", "ENABLED", null);
    }

    @Test
    @DisplayName("R-014 固定三节点名称不可修改")
    void saveNodesShouldRejectRenamedFixedNode() {
        when(pltApprovalFlowMapper.selectById(FLOW_ID)).thenReturn(flow("DISABLED", "PRODUCT_CREATE"));

        BizException exception = assertThrows(BizException.class, () -> flowService.saveNodes(FLOW_ID,
                nodes(nodeDto("INIT_APPROVE_1", "一级审批")), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.NODE_ORDER_INVALID.getCode(), exception.getCode());
        verify(pltApprovalNodeMapper, never()).insert(any(PltApprovalNode.class));
    }

    @Test
    @DisplayName("R-014 自定义节点不可排在终审之前")
    void saveNodesShouldRejectCustomNodeBeforeFixedNode() {
        when(pltApprovalFlowMapper.selectById(FLOW_ID)).thenReturn(flow("DISABLED", "PRODUCT_CREATE"));

        BizException exception = assertThrows(BizException.class, () -> flowService.saveNodes(FLOW_ID,
                nodes(nodeDto("CUSTOM_1", "风控复核"), nodeDto("INIT_FINAL", "终审")), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.NODE_ORDER_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("R-014 至少保留一个节点")
    void saveNodesShouldRejectEmptyNodes() {
        when(pltApprovalFlowMapper.selectById(FLOW_ID)).thenReturn(flow("DISABLED", "PRODUCT_CREATE"));

        BizException exception = assertThrows(BizException.class,
                () -> flowService.saveNodes(FLOW_ID, new FlowNodeSaveDTO(), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.NODE_ORDER_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("启用中的模板不可删除")
    void deleteShouldRejectEnabledFlow() {
        when(pltApprovalFlowMapper.selectById(FLOW_ID)).thenReturn(flow("ENABLED", "PRODUCT_CREATE"));

        BizException exception = assertThrows(BizException.class,
                () -> flowService.delete(FLOW_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.APPROVAL_STATE_CONFLICT.getCode(), exception.getCode());
        verify(pltApprovalFlowMapper, never()).deleteById(FLOW_ID);
    }

    private PltApprovalFlow flow(String status, String bizType) {
        PltApprovalFlow flow = new PltApprovalFlow();
        flow.setId(FLOW_ID);
        flow.setModuleCode(MODULE_PRODUCT);
        flow.setFlowName("产品审批流");
        flow.setBizType(bizType);
        flow.setStatus(status);
        flow.setTitlePrefix("${bizTitle}-");
        return flow;
    }

    private PltApprovalNode node(String code, String name, int seq) {
        PltApprovalNode node = new PltApprovalNode();
        node.setNodeCode(code);
        node.setNodeName(name);
        node.setNodeSeq(seq);
        return node;
    }

    private NodeDTO nodeDto(String code, String name) {
        NodeDTO dto = new NodeDTO();
        dto.setNodeCode(code);
        dto.setNodeName(name);
        dto.setResolverType("SPECIFIED");
        dto.setApproverId(1L);
        return dto;
    }

    private FlowNodeSaveDTO nodes(NodeDTO... nodes) {
        FlowNodeSaveDTO dto = new FlowNodeSaveDTO();
        dto.setNodes(List.of(nodes));
        return dto;
    }
}
