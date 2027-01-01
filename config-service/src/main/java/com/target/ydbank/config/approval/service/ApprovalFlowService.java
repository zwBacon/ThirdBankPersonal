package com.target.ydbank.config.approval.service;

import com.target.ydbank.config.approval.dto.FlowAddDTO;
import com.target.ydbank.config.approval.dto.FlowDetailVO;
import com.target.ydbank.config.approval.dto.FlowNodeSaveDTO;
import com.target.ydbank.config.approval.dto.FlowQueryDTO;
import com.target.ydbank.config.approval.dto.FlowUpdateDTO;
import com.target.ydbank.config.approval.dto.FlowVO;

import java.util.List;

/**
 * 审批流模板服务：新增、修改、启用与停用、复制、删除、节点编排、预览。
 * <p>
 * 依据《平台能力》10.1、R-014（固定三节点名称与顺序不可改、至少保留一个节点）、
 * R-015（同模块同业务类型仅允许一条启用中的模板）。
 */
public interface ApprovalFlowService {

    /**
     * 查询审批流模板列表。
     */
    List<FlowVO> list(FlowQueryDTO query);

    /**
     * 新增审批流模板：自动生成编号并创建固定三节点「初审 → 复审 → 终审」。
     */
    Long add(FlowAddDTO dto, String idempotentKey);

    /**
     * 修改审批流模板基础信息，不影响在途实例。
     */
    void update(Long flowId, FlowUpdateDTO dto, String idempotentKey);

    /**
     * 节点编排：整体提交节点列表，校验固定节点名称与相对顺序。
     */
    void saveNodes(Long flowId, FlowNodeSaveDTO dto, String idempotentKey);

    /**
     * 启用模板：校验节点完整性与同业务类型启用唯一性。
     */
    void enable(Long flowId, String moduleCode, String idempotentKey);

    /**
     * 停用模板，不影响在途实例。
     */
    void disable(Long flowId, String moduleCode, String idempotentKey);

    /**
     * 删除模板：启用中的模板不可删除。
     */
    void delete(Long flowId, String moduleCode, String idempotentKey);

    /**
     * 复制模板：生成停用状态的副本，节点配置一并复制。
     */
    Long copy(Long flowId, String moduleCode, String idempotentKey);

    /**
     * 模板详情，含节点列表（流程预览）。
     */
    FlowDetailVO getDetail(Long flowId, String moduleCode);
}
