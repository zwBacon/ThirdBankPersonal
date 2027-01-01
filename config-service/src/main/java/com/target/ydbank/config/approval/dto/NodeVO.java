package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 审批节点视图。
 */
@Data
public class NodeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String nodeName;

    /** 节点顺序 */
    private Integer nodeSeq;

    /** 审批人解析方式 */
    private String resolverType;

    /** 审批人机构 ID */
    private Long orgId;

    /** 审批人部门 ID */
    private Long deptId;

    /** 审批人岗位 ID */
    private Long positionId;

    /** 指定审批人 userId */
    private Long approverId;

    /** 代理人 userId */
    private Long delegateUserId;

    /** 代理人所属机构 ID */
    private Long delegateOrgId;

    /** 代理人所属部门 ID */
    private Long delegateDeptId;

    /** 代理人所属岗位 ID */
    private Long delegatePositionId;

    /** 退回指定节点时的目标节点编号 */
    private String backTargetNodeCode;

    /** 退回策略 */
    private String backStrategy;

    /** 审批意见是否必填：1-必填 / 0-非必填 */
    private Integer opinionRequired;

    /** 超时策略 */
    private String timeoutStrategy;

    /** 单节点时限（工作日） */
    private Integer timeoutWorkdays;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;
}
