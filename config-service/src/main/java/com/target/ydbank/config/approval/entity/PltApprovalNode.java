package com.target.ydbank.config.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 审批节点，对应 plt_approval_node：归属审批流模板，提交时快照到实例（R-016）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_approval_node")
public class PltApprovalNode extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 所属审批流模板 ID */
    private Long flowId;

    /** 节点编号，后端生成 */
    private String nodeCode;

    /** 节点名称 */
    private String nodeName;

    /** 节点顺序，从 1 开始 */
    private Integer nodeSeq;

    /** 审批人解析方式：SPECIFIED-指定人（仅保留该模式） */
    private String resolverType;

    /** 审批人所属机构 ID，四级联动选择与流程展示使用 */
    private Long orgId;

    /** 审批人所属部门 ID，四级联动选择与流程展示使用 */
    private Long deptId;

    /** 审批人所属岗位 ID，四级联动选择与流程展示使用 */
    private Long positionId;

    /** 指定审批人 userId */
    private Long approverId;

    /** 指定审批人的代理人 userId */
    private Long delegateUserId;

    /** 代理人所属机构 ID */
    private Long delegateOrgId;

    /** 代理人所属部门 ID */
    private Long delegateDeptId;

    /** 代理人所属岗位 ID */
    private Long delegatePositionId;

    /** 退回指定节点时的目标节点编号，backStrategy=SPECIFIED_NODE 时生效 */
    private String backTargetNodeCode;

    /** 退回策略：PREV_NODE / SPECIFIED_NODE / TERMINATE */
    private String backStrategy;

    /** 审批意见是否必填：1-必填 / 0-非必填 */
    private Integer opinionRequired;

    /** 超时策略：REMIND / REMIND_BACK / ESCALATE / BACK_SUBMITTER / TERMINATE */
    private String timeoutStrategy;

    /** 单节点时限（工作日），为空时按紧急程度默认值计算 */
    private Integer timeoutWorkdays;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
