package com.target.ydbank.config.approval.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.config.approval.dto.FlowAddDTO;
import com.target.ydbank.config.approval.dto.FlowDetailVO;
import com.target.ydbank.config.approval.dto.FlowNodeSaveDTO;
import com.target.ydbank.config.approval.dto.FlowQueryDTO;
import com.target.ydbank.config.approval.dto.FlowUpdateDTO;
import com.target.ydbank.config.approval.dto.FlowVO;
import com.target.ydbank.config.approval.dto.NodeDTO;
import com.target.ydbank.config.approval.dto.NodeVO;
import com.target.ydbank.config.approval.entity.PltApprovalFlow;
import com.target.ydbank.config.approval.entity.PltApprovalNode;
import com.target.ydbank.config.approval.enums.BackStrategy;
import com.target.ydbank.config.approval.enums.FlowStatus;
import com.target.ydbank.config.approval.enums.NodeResolverType;
import com.target.ydbank.config.approval.enums.TimeoutStrategy;
import com.target.ydbank.config.approval.mapper.PltApprovalFlowMapper;
import com.target.ydbank.config.approval.mapper.PltApprovalNodeMapper;
import com.target.ydbank.config.support.ModuleScope;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 审批流模板实现。
 * <p>
 * 依据 R-014：初始固定三节点「初审 → 复审 → 终审」，名称与相对顺序不可修改、可删除，至少保留一个节点；
 * 自定义节点仅可排在终审之后且编号以 CUSTOM_ 前缀标识。依据 R-015：同模块同业务类型仅允许一条启用中的模板。
 */
@Service
public class ApprovalFlowServiceImpl implements ApprovalFlowService {

    /** 新增模板幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "APPROVAL_FLOW_ADD";

    /** 修改模板幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "APPROVAL_FLOW_UPDATE";

    /** 节点编排幂等业务类型 */
    private static final String BIZ_TYPE_NODE = "APPROVAL_FLOW_NODE";

    /** 启停幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "APPROVAL_FLOW_STATUS";

    /** 删除幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "APPROVAL_FLOW_DELETE";

    /** 复制幂等业务类型 */
    private static final String BIZ_TYPE_COPY = "APPROVAL_FLOW_COPY";

    /** 标题模板固定前缀，由业务标题替换 ${bizTitle} 占位符 */
    private static final String TITLE_PREFIX = "${bizTitle}-";

    /** 自定义节点编号前缀 */
    private static final String CUSTOM_PREFIX = "CUSTOM_";

    /** 固定三节点：编号 → 名称，名称与相对顺序不可修改 */
    private static final Map<String, String> FIXED_NODES = fixedNodes();

    /** 新增场景的排他 ID 占位值 */
    private static final Long NO_EXCLUDE_ID = 0L;

    private final PltApprovalFlowMapper pltApprovalFlowMapper;

    private final PltApprovalNodeMapper pltApprovalNodeMapper;

    private final StringRedisTemplate redisTemplate;

    public ApprovalFlowServiceImpl(PltApprovalFlowMapper pltApprovalFlowMapper,
                                   PltApprovalNodeMapper pltApprovalNodeMapper,
                                   StringRedisTemplate redisTemplate) {
        this.pltApprovalFlowMapper = pltApprovalFlowMapper;
        this.pltApprovalNodeMapper = pltApprovalNodeMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<FlowVO> list(FlowQueryDTO query) {
        String module = ModuleScope.resolve(query.getModuleCode());
        List<PltApprovalFlow> flows = ModuleScope.inModule(module, () -> pltApprovalFlowMapper.selectList(
                Wrappers.<PltApprovalFlow>lambdaQuery()
                        .like(StringUtils.hasText(query.getFlowName()), PltApprovalFlow::getFlowName,
                                query.getFlowName())
                        .eq(StringUtils.hasText(query.getBizType()), PltApprovalFlow::getBizType,
                                query.getBizType())
                        .eq(StringUtils.hasText(query.getStatus()), PltApprovalFlow::getStatus, query.getStatus())
                        .orderByDesc(PltApprovalFlow::getId)));
        return flows.stream().map(this::toVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(FlowAddDTO dto, String idempotentKey) {
        String moduleCode = ModuleScope.resolve(dto.getModuleCode());
       return withIdempotent(BIZ_TYPE_ADD, idempotentKey,
                () -> ModuleScope.inModule(moduleCode, () -> createFlow(dto, moduleCode)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long flowId, FlowUpdateDTO dto, String idempotentKey) {
        String moduleCode = ModuleScope.resolve(dto.getModuleCode());
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> ModuleScope.inModule(moduleCode, () -> {
            PltApprovalFlow existing = requireFlow(flowId);
            if (FlowStatus.ENABLED.name().equals(existing.getStatus())
                    && !existing.getBizType().equals(dto.getBizType())
                    && pltApprovalFlowMapper.countEnabledByBizType(dto.getBizType(), flowId) > 0) {
                throw new BizException(ErrorCode.FLOW_ALREADY_ENABLED);
            }
            existing.setFlowName(dto.getFlowName());
            existing.setBizType(dto.getBizType());
            existing.setTitleSuffix(dto.getTitleSuffix());
            existing.setFlowDesc(dto.getFlowDesc());
            existing.setCcUserIds(dto.getCcUserIds());
            existing.setRemark(dto.getRemark());
            if (pltApprovalFlowMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            return null;
        }));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveNodes(Long flowId, FlowNodeSaveDTO dto, String idempotentKey) {
        String moduleCode = ModuleScope.resolve(dto == null ? null : dto.getModuleCode());
        withIdempotent(BIZ_TYPE_NODE, idempotentKey, () -> ModuleScope.inModule(moduleCode, () -> {
            PltApprovalFlow flow = requireFlow(flowId);
            List<NodeDTO> nodes = dto == null ? List.of() : dto.getNodes();
            validateNodes(nodes);
            pltApprovalNodeMapper.delete(Wrappers.<PltApprovalNode>lambdaQuery()
                    .eq(PltApprovalNode::getFlowId, flowId));
            int seq = 1;
            for (NodeDTO node : nodes) {
                pltApprovalNodeMapper.insert(toEntity(flow, node, seq++));
            }
            return null;
        }));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long flowId, String moduleCode, String idempotentKey) {
        String module = ModuleScope.resolve(moduleCode);
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> ModuleScope.inModule(module, () -> {
            PltApprovalFlow flow = requireFlow(flowId);
            if (FlowStatus.ENABLED.name().equals(flow.getStatus())) {
                return null;
            }
            List<PltApprovalNode> nodes = listNodes(flowId);
            if (nodes.isEmpty()) {
                throw new BizException(ErrorCode.NODE_ORDER_INVALID, "审批流至少保留一个节点");
            }
            if (pltApprovalFlowMapper.countEnabledByBizType(flow.getBizType(), flowId) > 0) {
                throw new BizException(ErrorCode.FLOW_ALREADY_ENABLED);
            }
            if (pltApprovalFlowMapper.casUpdateStatus(flowId, FlowStatus.DISABLED.name(),
                    FlowStatus.ENABLED.name(), UserContextHolder.get()) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            return null;
        }));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long flowId, String moduleCode, String idempotentKey) {
        String module = ModuleScope.resolve(moduleCode);
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> ModuleScope.inModule(module, () -> {
            PltApprovalFlow flow = requireFlow(flowId);
            if (FlowStatus.DISABLED.name().equals(flow.getStatus())) {
                return null;
            }
            if (pltApprovalFlowMapper.casUpdateStatus(flowId, FlowStatus.ENABLED.name(),
                    FlowStatus.DISABLED.name(), UserContextHolder.get()) == 0) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT);
            }
            return null;
        }));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long flowId, String moduleCode, String idempotentKey) {
        String module = ModuleScope.resolve(moduleCode);
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> ModuleScope.inModule(module, () -> {
            PltApprovalFlow flow = requireFlow(flowId);
            if (FlowStatus.ENABLED.name().equals(flow.getStatus())) {
                throw new BizException(ErrorCode.APPROVAL_STATE_CONFLICT, "启用中的模板不可删除，请先停用");
            }
            pltApprovalNodeMapper.delete(Wrappers.<PltApprovalNode>lambdaQuery()
                    .eq(PltApprovalNode::getFlowId, flowId));
            pltApprovalFlowMapper.deleteById(flowId);
            return null;
        }));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long copy(Long flowId, String moduleCode, String idempotentKey) {
        String module = ModuleScope.resolve(moduleCode);
        return withIdempotent(BIZ_TYPE_COPY, idempotentKey, () -> ModuleScope.inModule(module, () -> {
            PltApprovalFlow source = requireFlow(flowId);
            List<PltApprovalNode> sourceNodes = listNodes(flowId);
            PltApprovalFlow target = new PltApprovalFlow();
            target.setModuleCode(source.getModuleCode());
            target.setFlowCode(generateFlowCode());
            target.setFlowName(source.getFlowName() + "-副本");
            target.setBizType(source.getBizType());
            target.setTitlePrefix(source.getTitlePrefix());
            target.setTitleSuffix(source.getTitleSuffix());
            target.setFlowDesc(source.getFlowDesc());
            target.setCcUserIds(source.getCcUserIds());
            target.setStatus(FlowStatus.DISABLED.name());
            target.setRemark(source.getRemark());
            pltApprovalFlowMapper.insert(target);
            for (PltApprovalNode node : sourceNodes) {
                PltApprovalNode copy = new PltApprovalNode();
                copy.setModuleCode(node.getModuleCode());
                copy.setFlowId(target.getId());
                copy.setNodeCode(node.getNodeCode());
                copy.setNodeName(node.getNodeName());
                copy.setNodeSeq(node.getNodeSeq());
                copy.setResolverType(node.getResolverType());
                copy.setOrgId(node.getOrgId());
                copy.setDeptId(node.getDeptId());
                copy.setPositionId(node.getPositionId());
                copy.setApproverId(node.getApproverId());
                copy.setDelegateUserId(node.getDelegateUserId());
                copy.setDelegateOrgId(node.getDelegateOrgId());
                copy.setDelegateDeptId(node.getDelegateDeptId());
                copy.setDelegatePositionId(node.getDelegatePositionId());
                copy.setBackTargetNodeCode(node.getBackTargetNodeCode());
                copy.setBackStrategy(node.getBackStrategy());
                copy.setOpinionRequired(node.getOpinionRequired());
                copy.setTimeoutStrategy(node.getTimeoutStrategy());
                copy.setTimeoutWorkdays(node.getTimeoutWorkdays());
                copy.setStatus(node.getStatus());
                copy.setRemark(node.getRemark());
                pltApprovalNodeMapper.insert(copy);
            }
            return target.getId();
        }));
    }

    @Override
    public FlowDetailVO getDetail(Long flowId, String moduleCode) {
        String module = ModuleScope.resolve(moduleCode);
        return ModuleScope.inModule(module, () -> {
            PltApprovalFlow flow = requireFlow(flowId);
            FlowDetailVO vo = new FlowDetailVO();
            vo.setId(flow.getId());
            vo.setModuleCode(flow.getModuleCode());
            vo.setFlowCode(flow.getFlowCode());
            vo.setFlowName(flow.getFlowName());
            vo.setBizType(flow.getBizType());
            vo.setTitlePrefix(flow.getTitlePrefix());
            vo.setTitleSuffix(flow.getTitleSuffix());
            vo.setFlowDesc(flow.getFlowDesc());
            vo.setCcUserIds(flow.getCcUserIds());
            vo.setStatus(flow.getStatus());
            vo.setRemark(flow.getRemark());
            vo.setVersion(flow.getVersion());
            vo.setNodes(listNodes(flowId).stream().map(this::toVO).toList());
            return vo;
        });
    }

    /**
     * 新增模板：编号后端生成，状态停用，并自动创建固定三节点。
     */
    private Long createFlow(FlowAddDTO dto, String moduleCode) {
        PltApprovalFlow entity = new PltApprovalFlow();
        entity.setModuleCode(moduleCode);
        entity.setFlowCode(generateFlowCode());
        entity.setFlowName(dto.getFlowName());
        entity.setBizType(dto.getBizType());
        entity.setTitlePrefix(TITLE_PREFIX);
        entity.setTitleSuffix(dto.getTitleSuffix());
        entity.setFlowDesc(dto.getFlowDesc());
        entity.setCcUserIds(dto.getCcUserIds());
        entity.setStatus(FlowStatus.DISABLED.name());
        entity.setRemark(dto.getRemark());
        pltApprovalFlowMapper.insert(entity);
        int seq = 1;
        for (Map.Entry<String, String> fixed : FIXED_NODES.entrySet()) {
            PltApprovalNode node = new PltApprovalNode();
            node.setModuleCode(entity.getModuleCode());
            node.setFlowId(entity.getId());
            node.setNodeCode(fixed.getKey());
            node.setNodeName(fixed.getValue());
            node.setNodeSeq(seq);
            node.setResolverType(NodeResolverType.SPECIFIED.name());
            // 首节点没有前一节点，退回策略只能是终止流程
            node.setBackStrategy(seq == 1 ? BackStrategy.TERMINATE.name() : BackStrategy.PREV_NODE.name());
            seq++;
            node.setOpinionRequired(0);
            node.setTimeoutStrategy(TimeoutStrategy.REMIND_BACK.name());
            node.setStatus(FlowStatus.ENABLED.name());
            pltApprovalNodeMapper.insert(node);
        }
        return entity.getId();
    }

    /**
     * 节点编排校验（R-014）：固定三节点名称与相对顺序不可改，自定义节点仅可排在终审之后，至少一个节点。
     */
    private void validateNodes(List<NodeDTO> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            throw new BizException(ErrorCode.NODE_ORDER_INVALID, "审批流至少保留一个节点");
        }
        int lastFixedIndex = -1;
        boolean customStarted = false;
        boolean finalSeen = false;
        Set<String> seenCodes = new HashSet<>();
        for (NodeDTO node : nodes) {
            String code = node.getNodeCode();
            if (StringUtils.hasText(code) && FIXED_NODES.containsKey(code)) {
                if (!FIXED_NODES.get(code).equals(node.getNodeName())) {
                    throw new BizException(ErrorCode.NODE_ORDER_INVALID,
                            "固定节点名称不可修改：" + FIXED_NODES.get(code));
                }
                if (customStarted) {
                    throw new BizException(ErrorCode.NODE_ORDER_INVALID, "固定节点不可排在自定义节点之后");
                }
                int fixedIndex = new ArrayList<>(FIXED_NODES.keySet()).indexOf(code);
                if (fixedIndex <= lastFixedIndex) {
                    throw new BizException(ErrorCode.NODE_ORDER_INVALID, "固定节点顺序须为初审 → 复审 → 终审");
                }
                lastFixedIndex = fixedIndex;
                if ("INIT_FINAL".equals(code)) {
                    finalSeen = true;
                }
                continue;
            }
            customStarted = true;
            if (!finalSeen) {
                throw new BizException(ErrorCode.NODE_ORDER_INVALID, "自定义节点仅可排在终审之后");
            }
            if (StringUtils.hasText(code) && !code.startsWith(CUSTOM_PREFIX)) {
                throw new BizException(ErrorCode.NODE_ORDER_INVALID, "自定义节点编号须以 CUSTOM_ 开头");
            }
        }
        for (NodeDTO node : nodes) {
            if (StringUtils.hasText(node.getNodeCode()) && !seenCodes.add(node.getNodeCode())) {
                throw new BizException(ErrorCode.NODE_ORDER_INVALID, "节点编号不可重复");
            }
        }
        validateApproverAndBackTarget(nodes);
    }

    /**
     * 指定人节点必须配置审批人，配置代理人时不得与审批人相同（《平台能力》10.1）；
     * 首节点无上一节点，退回策略只能为终止流程；退回指定节点必须选择当前节点之前的目标节点。
     */
    private void validateApproverAndBackTarget(List<NodeDTO> nodes) {
        Map<String, Integer> indexByCode = new HashMap<>();
        for (int index = 0; index < nodes.size(); index++) {
            String code = nodes.get(index).getNodeCode();
            if (StringUtils.hasText(code)) {
                indexByCode.put(code, index);
            }
        }
        for (int index = 0; index < nodes.size(); index++) {
            NodeDTO node = nodes.get(index);
            if (NodeResolverType.SPECIFIED.name().equals(node.getResolverType())) {
                if (node.getApproverId() == null) {
                    throw new BizException(ErrorCode.PARAM_MISSING,
                            "节点「" + node.getNodeName() + "」必须选择审批人");
                }
                if (node.getDelegateUserId() == null) {
                    throw new BizException(ErrorCode.PARAM_MISSING,
                            "节点「" + node.getNodeName() + "」必须选择代理人");
                }
                if (node.getApproverId().equals(node.getDelegateUserId())) {
                    throw new BizException(ErrorCode.PARAM_INVALID,
                            "节点「" + node.getNodeName() + "」代理人不能与审批人相同");
                }
            }
            if (index == 0) {
                if (!BackStrategy.TERMINATE.name().equals(node.getBackStrategy())) {
                    throw new BizException(ErrorCode.NODE_ORDER_INVALID,
                            "节点「" + node.getNodeName() + "」是首节点，没有上一节点，退回策略只能为终止流程");
                }
                continue;
            }
            if (BackStrategy.SPECIFIED_NODE.name().equals(node.getBackStrategy())) {
                if (!StringUtils.hasText(node.getBackTargetNodeCode())) {
                    throw new BizException(ErrorCode.PARAM_MISSING,
                            "节点「" + node.getNodeName() + "」退回指定节点时必须选择目标节点");
                }
                Integer targetIndex = indexByCode.get(node.getBackTargetNodeCode());
                if (targetIndex == null || targetIndex >= index) {
                    throw new BizException(ErrorCode.NODE_ORDER_INVALID,
                            "节点「" + node.getNodeName() + "」退回目标节点必须是其之前的节点");
                }
            }
        }
    }

    /**
     * 节点实体组装：自定义节点编号缺省时按顺序生成。
     */
    private PltApprovalNode toEntity(PltApprovalFlow flow, NodeDTO dto, int seq) {
        PltApprovalNode node = new PltApprovalNode();
        node.setModuleCode(flow.getModuleCode());
        node.setFlowId(flow.getId());
        node.setNodeCode(StringUtils.hasText(dto.getNodeCode()) ? dto.getNodeCode() : CUSTOM_PREFIX + seq);
        node.setNodeName(dto.getNodeName());
        node.setNodeSeq(seq);
        node.setResolverType(dto.getResolverType());
        node.setOrgId(dto.getOrgId());
        node.setDeptId(dto.getDeptId());
        node.setPositionId(dto.getPositionId());
        node.setApproverId(dto.getApproverId());
        node.setDelegateUserId(dto.getDelegateUserId());
        node.setDelegateOrgId(dto.getDelegateOrgId());
        node.setDelegateDeptId(dto.getDelegateDeptId());
        node.setDelegatePositionId(dto.getDelegatePositionId());
        node.setBackTargetNodeCode(dto.getBackTargetNodeCode());
        node.setBackStrategy(StringUtils.hasText(dto.getBackStrategy())
                ? dto.getBackStrategy() : BackStrategy.PREV_NODE.name());
        node.setOpinionRequired(dto.getOpinionRequired() == null ? 0 : dto.getOpinionRequired());
        node.setTimeoutStrategy(StringUtils.hasText(dto.getTimeoutStrategy())
                ? dto.getTimeoutStrategy() : TimeoutStrategy.REMIND_BACK.name());
        node.setTimeoutWorkdays(dto.getTimeoutWorkdays());
        node.setStatus(FlowStatus.ENABLED.name());
        node.setRemark(dto.getRemark());
        return node;
    }

    private List<PltApprovalNode> listNodes(Long flowId) {
        return pltApprovalNodeMapper.selectList(Wrappers.<PltApprovalNode>lambdaQuery()
                .eq(PltApprovalNode::getFlowId, flowId)
                .orderByAsc(PltApprovalNode::getNodeSeq)
                .orderByAsc(PltApprovalNode::getId));
    }

    private PltApprovalFlow requireFlow(Long flowId) {
        PltApprovalFlow flow = flowId == null ? null : pltApprovalFlowMapper.selectById(flowId);
        if (flow == null) {
            throw new BizException(ErrorCode.FLOW_NOT_FOUND);
        }
        return flow;
    }

    private String generateFlowCode() {
        return "AF" + IdWorker.getId();
    }

    private FlowVO toVO(PltApprovalFlow flow) {
        FlowVO vo = new FlowVO();
        vo.setId(flow.getId());
        vo.setModuleCode(flow.getModuleCode());
        vo.setFlowCode(flow.getFlowCode());
        vo.setFlowName(flow.getFlowName());
        vo.setBizType(flow.getBizType());
        vo.setTitlePrefix(flow.getTitlePrefix());
        vo.setTitleSuffix(flow.getTitleSuffix());
        vo.setFlowDesc(flow.getFlowDesc());
        vo.setCcUserIds(flow.getCcUserIds());
        vo.setStatus(flow.getStatus());
        vo.setRemark(flow.getRemark());
        vo.setVersion(flow.getVersion());
        return vo;
    }

    private NodeVO toVO(PltApprovalNode node) {
        NodeVO vo = new NodeVO();
        vo.setId(node.getId());
        vo.setNodeCode(node.getNodeCode());
        vo.setNodeName(node.getNodeName());
        vo.setNodeSeq(node.getNodeSeq());
        vo.setResolverType(node.getResolverType());
        vo.setOrgId(node.getOrgId());
        vo.setDeptId(node.getDeptId());
        vo.setPositionId(node.getPositionId());
        vo.setApproverId(node.getApproverId());
        vo.setDelegateUserId(node.getDelegateUserId());
        vo.setDelegateOrgId(node.getDelegateOrgId());
        vo.setDelegateDeptId(node.getDelegateDeptId());
        vo.setDelegatePositionId(node.getDelegatePositionId());
        vo.setBackTargetNodeCode(node.getBackTargetNodeCode());
        vo.setBackStrategy(node.getBackStrategy());
        vo.setOpinionRequired(node.getOpinionRequired());
        vo.setTimeoutStrategy(node.getTimeoutStrategy());
        vo.setTimeoutWorkdays(node.getTimeoutWorkdays());
        vo.setStatus(node.getStatus());
        vo.setRemark(node.getRemark());
        return vo;
    }

    private static Map<String, String> fixedNodes() {
        Map<String, String> nodes = new LinkedHashMap<>();
        nodes.put("INIT_APPROVE_1", "初审");
        nodes.put("INIT_APPROVE_2", "复审");
        nodes.put("INIT_FINAL", "终审");
        return nodes;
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
