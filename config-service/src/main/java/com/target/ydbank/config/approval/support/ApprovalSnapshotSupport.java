package com.target.ydbank.config.approval.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.config.approval.dto.NodeSnapshotDTO;
import com.target.ydbank.config.approval.entity.PltApprovalInstance;
import com.target.ydbank.config.approval.entity.PltApprovalNode;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 节点快照读写：提交时固化节点配置（R-016），在途流转只读快照，模板变更不影响在途实例。
 */
@Component
public class ApprovalSnapshotSupport {

    private final ObjectMapper objectMapper;

    public ApprovalSnapshotSupport(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 节点列表序列化为快照 JSON。
     */
    public String write(List<PltApprovalNode> nodes) {
        List<NodeSnapshotDTO> snapshots = nodes.stream().map(this::toSnapshot).toList();
        try {
            return objectMapper.writeValueAsString(snapshots);
        } catch (JsonProcessingException ex) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, ex);
        }
    }

    /**
     * 解析实例节点快照，未快照时返回空列表。
     */
    public List<NodeSnapshotDTO> parse(PltApprovalInstance instance) {
        if (instance == null || !StringUtils.hasText(instance.getNodeSnapshot())) {
            return List.of();
        }
        try {
            return objectMapper.readValue(instance.getNodeSnapshot(),
                    new TypeReference<List<NodeSnapshotDTO>>() {
                    });
        } catch (JsonProcessingException ex) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, ex);
        }
    }

    /**
     * 按节点 ID 定位快照节点，不存在返回 null。
     */
    public NodeSnapshotDTO findNode(PltApprovalInstance instance, Long nodeId) {
        if (nodeId == null) {
            return null;
        }
        return parse(instance).stream()
                .filter(node -> node.getNodeId() != null && node.getNodeId().equals(nodeId))
                .findFirst().orElse(null);
    }

    /**
     * 按节点 ID 定位快照节点，不存在即报节点不存在。
     */
    public NodeSnapshotDTO requireNode(PltApprovalInstance instance, Long nodeId) {
        NodeSnapshotDTO node = findNode(instance, nodeId);
        if (node == null) {
            throw new BizException(ErrorCode.NODE_NOT_FOUND);
        }
        return node;
    }

    /**
     * 节点快照下标，用于判断是否终审。
     */
    public int indexOfNode(List<NodeSnapshotDTO> nodes, Long nodeId) {
        for (int index = 0; index < nodes.size(); index++) {
            if (nodes.get(index).getNodeId() != null && nodes.get(index).getNodeId().equals(nodeId)) {
                return index;
            }
        }
        return -1;
    }

    /**
     * 节点实体转快照对象。
     */
    public NodeSnapshotDTO toSnapshot(PltApprovalNode node) {
        NodeSnapshotDTO snapshot = new NodeSnapshotDTO();
        snapshot.setNodeId(node.getId());
        snapshot.setNodeCode(node.getNodeCode());
        snapshot.setNodeName(node.getNodeName());
        snapshot.setNodeSeq(node.getNodeSeq());
        snapshot.setResolverType(node.getResolverType());
        snapshot.setOrgId(node.getOrgId());
        snapshot.setDeptId(node.getDeptId());
        snapshot.setPositionId(node.getPositionId());
        snapshot.setApproverId(node.getApproverId());
        snapshot.setDelegateUserId(node.getDelegateUserId());
        snapshot.setDelegateOrgId(node.getDelegateOrgId());
        snapshot.setDelegateDeptId(node.getDelegateDeptId());
        snapshot.setDelegatePositionId(node.getDelegatePositionId());
        snapshot.setBackTargetNodeCode(node.getBackTargetNodeCode());
        snapshot.setBackStrategy(node.getBackStrategy());
        snapshot.setOpinionRequired(node.getOpinionRequired());
        snapshot.setTimeoutStrategy(node.getTimeoutStrategy());
        snapshot.setTimeoutWorkdays(node.getTimeoutWorkdays());
        return snapshot;
    }
}
