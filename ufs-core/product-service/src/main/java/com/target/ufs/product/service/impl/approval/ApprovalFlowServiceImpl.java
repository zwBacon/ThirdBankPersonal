package com.target.ufs.product.service.impl.approval;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.approval.ApprovalFlowSaveRequest;
import com.target.ufs.product.dto.request.approval.ApprovalNodeRequest;
import com.target.ufs.product.entity.approval.AurumApprovalFlow;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.approval.AurumApprovalNode;
import com.target.ufs.product.mapper.approval.AurumApprovalFlowMapper;
import com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper;
import com.target.ufs.product.mapper.approval.AurumApprovalNodeMapper;
import com.target.ufs.product.service.approval.ApprovalFlowService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApprovalFlowServiceImpl implements ApprovalFlowService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_DISABLED = "DISABLED";

    private final AurumApprovalFlowMapper approvalFlowMapper;
    private final AurumApprovalInstanceMapper approvalInstanceMapper;
    private final AurumApprovalNodeMapper approvalNodeMapper;

    @Override
    public Page<AurumApprovalFlow> page(Integer pageNum, Integer pageSize,
                                        String keyword, String bizType, String status) {
        Page<AurumApprovalFlow> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumApprovalFlow> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(StringUtils.hasText(keyword), w -> w
                        .like(AurumApprovalFlow::getFlowCode, keyword)
                        .or()
                        .like(AurumApprovalFlow::getFlowName, keyword))
                .eq(StringUtils.hasText(bizType), AurumApprovalFlow::getBizType, bizType)
                .eq(StringUtils.hasText(status), AurumApprovalFlow::getStatus, status)
                .orderByDesc(AurumApprovalFlow::getCreatedAt);
        Page<AurumApprovalFlow> result = approvalFlowMapper.selectPage(page, wrapper);
        result.getRecords().forEach(this::fillNodes);
        return result;
    }

    @Override
    public AurumApprovalFlow detail(Long id) {
        AurumApprovalFlow flow = require(id);
        fillNodes(flow);
        return flow;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ApprovalFlowSaveRequest request, Long operatorId) {
        checkFlowCodeUnique(request.getFlowCode(), null);
        String status = normalizeStatus(request.getStatus(), request.getEnabledFlag(), STATUS_DRAFT);
        validateNodes(request.getNodes(), status);

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumApprovalFlow flow = new AurumApprovalFlow();
        flow.setFlowCode(request.getFlowCode().trim());
        flow.setFlowName(request.getFlowName().trim());
        flow.setBizType(request.getBizType());
        flow.setStatus(status);
        flow.setEnabledFlag(STATUS_ACTIVE.equals(status) ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode());
        flow.setAllowCc(Integer.valueOf(1).equals(request.getAllowCc()) ? 1 : 0);
        flow.setAllowSelfApprove(Integer.valueOf(1).equals(request.getAllowSelfApprove()) ? 1 : 0);
        flow.setInstanceTitleTemplate(request.getInstanceTitleTemplate());
        flow.setDescription(request.getDescription());
        flow.setNodeConfig(buildNodeConfig(request.getNodes()));
        flow.setCreatedBy(opId);
        flow.setCreatedAt(now);
        flow.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        flow.setVersion(ProductConstants.INITIAL_VERSION);
        approvalFlowMapper.insert(flow);

        saveNodes(flow.getId(), request.getNodes(), opId, now);
        if (STATUS_ACTIVE.equals(status)) {
            disableSiblings(flow.getBizType(), flow.getId(), opId);
        }
        fillNodes(flow);
        return flow.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ApprovalFlowSaveRequest request, Long operatorId) {
        AurumApprovalFlow flow = require(id);
        checkFlowCodeUnique(request.getFlowCode(), id);
        String status = normalizeStatus(request.getStatus(), request.getEnabledFlag(), flow.getStatus());
        validateNodes(request.getNodes(), status);
        assertNoRunningInstance(id);

        String opId = String.valueOf(operatorId);
        String now = ProductDateRangeUtils.nowStr();

        flow.setFlowCode(request.getFlowCode().trim());
        flow.setFlowName(request.getFlowName().trim());
        flow.setBizType(request.getBizType());
        flow.setStatus(status);
        flow.setEnabledFlag(STATUS_ACTIVE.equals(status) ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode());
        flow.setAllowCc(Integer.valueOf(1).equals(request.getAllowCc()) ? 1 : 0);
        flow.setAllowSelfApprove(Integer.valueOf(1).equals(request.getAllowSelfApprove()) ? 1 : 0);
        flow.setInstanceTitleTemplate(request.getInstanceTitleTemplate());
        flow.setDescription(request.getDescription());
        flow.setNodeConfig(buildNodeConfig(request.getNodes()));
        flow.setUpdatedBy(opId);
        flow.setUpdatedAt(now);
        approvalFlowMapper.updateById(flow);

        approvalNodeMapper.delete(new LambdaQueryWrapper<AurumApprovalNode>()
                .eq(AurumApprovalNode::getFlowId, id));
        saveNodes(id, request.getNodes(), opId, now);
        if (STATUS_ACTIVE.equals(status)) {
            disableSiblings(flow.getBizType(), flow.getId(), opId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        require(id);
        assertNoRunningInstance(id);
        Long count = approvalInstanceMapper.selectCount(
                new LambdaQueryWrapper<AurumApprovalInstance>()
                        .eq(AurumApprovalInstance::getFlowId, String.valueOf(id)));
        if (count != null && count > 0) {
            throw new BizException(ErrorCodeEnum.APPROVAL_FLOW_HAS_INSTANCE);
        }
        approvalFlowMapper.deleteById(id);
        approvalNodeMapper.delete(new LambdaQueryWrapper<AurumApprovalNode>()
                .eq(AurumApprovalNode::getFlowId, id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleEnabled(Long id, String status, Long operatorId) {
        AurumApprovalFlow flow = require(id);
        String next = STATUS_ACTIVE.equalsIgnoreCase(status) ? STATUS_ACTIVE : STATUS_DISABLED;
        if (STATUS_ACTIVE.equals(next)) {
            List<AurumApprovalNode> nodes = nodes(id);
            if (nodes.isEmpty()) {
                throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL, "审批流至少需要一个审批节点");
            }
            boolean missingApprover = nodes.stream().anyMatch(n -> n.getApproverUserId() == null);
            if (missingApprover) {
                throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL, "启用前需为每个节点指定审批人");
            }
        }
        flow.setStatus(next);
        flow.setEnabledFlag(STATUS_ACTIVE.equals(next) ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode());
        flow.setUpdatedBy(String.valueOf(operatorId));
        flow.setUpdatedAt(ProductDateRangeUtils.nowStr());
        approvalFlowMapper.updateById(flow);
        if (STATUS_ACTIVE.equals(next)) {
            disableSiblings(flow.getBizType(), flow.getId(), String.valueOf(operatorId));
        }
    }

    @Override
    public AurumApprovalFlow findEnabledByBizType(String bizType) {
        if (!StringUtils.hasText(bizType)) return null;
        AurumApprovalFlow flow = approvalFlowMapper.selectOne(
                new LambdaQueryWrapper<AurumApprovalFlow>()
                        .eq(AurumApprovalFlow::getBizType, bizType)
                        .eq(AurumApprovalFlow::getStatus, STATUS_ACTIVE)
                        .orderByDesc(AurumApprovalFlow::getCreatedAt)
                        .last("limit 1"));
        if (flow != null) fillNodes(flow);
        return flow;
    }

    @Override
    public List<AurumApprovalNode> nodes(Long flowId) {
        return approvalNodeMapper.selectList(new LambdaQueryWrapper<AurumApprovalNode>()
                .eq(AurumApprovalNode::getFlowId, flowId)
                .eq(AurumApprovalNode::getStatus, STATUS_ACTIVE)
                .orderByAsc(AurumApprovalNode::getSortNo)
                .orderByAsc(AurumApprovalNode::getId));
    }

    @Override
    public long countNodeRefs(String targetType, Long targetId) {
        if (!StringUtils.hasText(targetType) || targetId == null) return 0L;
        List<Long> activeFlowIds = approvalFlowMapper.selectList(
                        new LambdaQueryWrapper<AurumApprovalFlow>()
                                .eq(AurumApprovalFlow::getStatus, STATUS_ACTIVE))
                .stream().map(AurumApprovalFlow::getId).toList();
        if (activeFlowIds.isEmpty()) return 0L;
        LambdaQueryWrapper<AurumApprovalNode> wrapper = new LambdaQueryWrapper<AurumApprovalNode>()
                .in(AurumApprovalNode::getFlowId, activeFlowIds);
        switch (targetType.toUpperCase()) {
            case "ORG" -> wrapper.eq(AurumApprovalNode::getApproverOrgId, targetId);
            case "DEPT" -> wrapper.eq(AurumApprovalNode::getApproverDeptId, targetId);
            case "POSITION" -> wrapper.eq(AurumApprovalNode::getApproverPositionId, targetId);
            case "USER" -> wrapper.eq(AurumApprovalNode::getApproverUserId, targetId);
            default -> {
                return 0L;
            }
        }
        return approvalNodeMapper.selectCount(wrapper);
    }

    private void saveNodes(Long flowId, List<ApprovalNodeRequest> nodes, String opId, String now) {
        if (CollectionUtils.isEmpty(nodes)) return;
        int order = 1;
        for (ApprovalNodeRequest request : nodes) {
            AurumApprovalNode node = new AurumApprovalNode();
            node.setFlowId(flowId);
            node.setNodeCode("NODE_" + order);
            node.setNodeName(request.getNodeName().trim());
            node.setApproverOrgId(request.getApproverOrgId());
            node.setApproverOrgName(request.getApproverOrgName());
            node.setApproverDeptId(request.getApproverDeptId());
            node.setApproverDeptName(request.getApproverDeptName());
            node.setApproverPositionId(request.getApproverPositionId());
            node.setApproverPositionName(request.getApproverPositionName());
            node.setApproverUserId(request.getApproverUserId());
            node.setApproverUserName(request.getApproverUserName());
            node.setRejectStrategy(StringUtils.hasText(request.getRejectStrategy())
                    ? request.getRejectStrategy() : "TO_INITIATOR");
            node.setRejectTargetNodeId(request.getRejectTargetNodeId());
            node.setAllowCc(Integer.valueOf(1).equals(request.getAllowCc()) ? 1 : 0);
            node.setCcUserIds(request.getCcUserIds());
            node.setTimeoutHours(request.getTimeoutHours());
            node.setTimeoutAction(request.getTimeoutAction());
            node.setTimeoutTargetUserId(request.getTimeoutTargetUserId());
            node.setAutoPassRule(request.getAutoPassRule());
            node.setCommentRequired(Integer.valueOf(0).equals(request.getCommentRequired()) ? 0 : 1);
            node.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : STATUS_ACTIVE);
            node.setSortNo(order);
            node.setDescription(request.getDescription());
            node.setCreatedBy(opId);
            node.setCreatedAt(now);
            node.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            node.setVersion(ProductConstants.INITIAL_VERSION);
            approvalNodeMapper.insert(node);
            order++;
        }
    }

    private void validateNodes(List<ApprovalNodeRequest> nodes, String flowStatus) {
        if (CollectionUtils.isEmpty(nodes)) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL, "审批流至少需要一个审批节点");
        }
        boolean active = STATUS_ACTIVE.equals(flowStatus);
        int index = 1;
        for (ApprovalNodeRequest node : nodes) {
            if (node == null || !StringUtils.hasText(node.getNodeName())) {
                throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL,
                        "第 " + index + " 个审批节点名称不能为空");
            }
            if (!StringUtils.hasText(node.getRejectStrategy())) {
                node.setRejectStrategy("TO_INITIATOR");
            }
            if (active && node.getApproverUserId() == null) {
                throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL,
                        "节点「" + node.getNodeName() + "」启用前必须指定审批人");
            }
            if ("TO_NODE".equals(node.getRejectStrategy()) && node.getRejectTargetNodeId() == null) {
                throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL,
                        "节点「" + node.getNodeName() + "」驳回策略为退回指定节点时必须选择目标节点");
            }
            if ("AUTO_TRANSFER".equals(node.getTimeoutAction()) || "ESCALATE".equals(node.getTimeoutAction())) {
                if (node.getTimeoutTargetUserId() == null) {
                    throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL,
                            "节点「" + node.getNodeName() + "」超时动作需要指定目标用户");
                }
            }
            index++;
        }
    }

    private String buildNodeConfig(List<ApprovalNodeRequest> nodes) {
        if (CollectionUtils.isEmpty(nodes)) return "[]";
        List<String> items = new ArrayList<>();
        int order = 1;
        for (ApprovalNodeRequest node : nodes) {
            items.add("{\"code\":\"NODE_" + order + "\",\"name\":\""
                    + node.getNodeName().replace("\"", "") + "\",\"role\":\"APPROVER\"}");
            order++;
        }
        return "[" + String.join(",", items) + "]";
    }

    private String normalizeStatus(String status, String enabledFlag, String fallback) {
        if (StringUtils.hasText(status)) {
            String value = status.toUpperCase();
            if (!STATUS_ACTIVE.equals(value) && !STATUS_DRAFT.equals(value) && !STATUS_DISABLED.equals(value)) {
                throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL, "审批流状态不合法");
            }
            return value;
        }
        if (StringUtils.hasText(enabledFlag)) {
            return BoolStrEnum.TRUE.getCode().equalsIgnoreCase(enabledFlag) ? STATUS_ACTIVE : STATUS_DISABLED;
        }
        return fallback;
    }

    private void assertNoRunningInstance(Long flowId) {
        Long running = approvalInstanceMapper.selectCount(new LambdaQueryWrapper<AurumApprovalInstance>()
                .eq(AurumApprovalInstance::getFlowId, String.valueOf(flowId))
                .eq(AurumApprovalInstance::getStatus, "PENDING"));
        if (running != null && running > 0) {
            throw new BizException(ErrorCodeEnum.PARAM_INVALID_DETAIL,
                    "审批流存在进行中的审批实例，禁止修改节点配置");
        }
    }

    private void disableSiblings(String bizType, Long excludeId, String operatorId) {
        if (!StringUtils.hasText(bizType)) return;
        List<AurumApprovalFlow> siblings = approvalFlowMapper.selectList(
                new LambdaQueryWrapper<AurumApprovalFlow>()
                        .eq(AurumApprovalFlow::getBizType, bizType)
                        .eq(AurumApprovalFlow::getStatus, STATUS_ACTIVE)
                        .ne(excludeId != null, AurumApprovalFlow::getId, excludeId));
        if (CollectionUtils.isEmpty(siblings)) return;
        String now = ProductDateRangeUtils.nowStr();
        for (AurumApprovalFlow sibling : siblings) {
            sibling.setStatus(STATUS_DISABLED);
            sibling.setEnabledFlag(BoolStrEnum.FALSE.getCode());
            sibling.setUpdatedBy(operatorId);
            sibling.setUpdatedAt(now);
            approvalFlowMapper.updateById(sibling);
        }
    }

    private void fillNodes(AurumApprovalFlow flow) {
        flow.setNodes(approvalNodeMapper.selectList(new LambdaQueryWrapper<AurumApprovalNode>()
                .eq(AurumApprovalNode::getFlowId, flow.getId())
                .orderByAsc(AurumApprovalNode::getSortNo)));
    }

    private AurumApprovalFlow require(Long id) {
        AurumApprovalFlow flow = approvalFlowMapper.selectById(id);
        if (flow == null) throw new BizException(ErrorCodeEnum.APPROVAL_FLOW_NOT_EXIST);
        return flow;
    }

    private void checkFlowCodeUnique(String flowCode, Long excludeId) {
        LambdaQueryWrapper<AurumApprovalFlow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AurumApprovalFlow::getFlowCode, flowCode);
        if (excludeId != null) {
            wrapper.ne(AurumApprovalFlow::getId, excludeId);
        }
        Long count = approvalFlowMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException(ErrorCodeEnum.APPROVAL_FLOW_CODE_DUPLICATE);
        }
    }
}
