package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 审批节点配置请求：节点编排以整体列表提交，顺序以列表下标重新编号。
 */
@Data
public class NodeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 节点编号：固定三节点由后端维护，自定义节点为空时由后端生成 */
    @Size(max = 64, message = "节点编号长度不能超过 64")
    private String nodeCode;

    /** 节点名称 */
    @NotBlank(message = "节点名称不能为空")
    @Size(max = 128, message = "节点名称长度不能超过 128")
    private String nodeName;

    /** 审批人解析方式：仅支持 SPECIFIED-指定人 */
    @NotBlank(message = "审批人解析方式不能为空")
    @Pattern(regexp = "SPECIFIED", message = "审批人解析方式只能为 SPECIFIED")
    private String resolverType;

    /** 审批人机构 ID，按岗位解析时使用 */
    private Long orgId;

    /** 审批人部门 ID，按岗位解析时使用 */
    private Long deptId;

    /** 审批人岗位 ID，按岗位解析时使用 */
    private Long positionId;

    /** 指定审批人 userId，指定人方式使用 */
    private Long approverId;

    /** 指定审批人的代理人 userId */
    private Long delegateUserId;

    /** 代理人所属机构 ID */
    private Long delegateOrgId;

    /** 代理人所属部门 ID */
    private Long delegateDeptId;

    /** 代理人所属岗位 ID */
    private Long delegatePositionId;

    /** 退回指定节点时的目标节点编号：backStrategy=SPECIFIED_NODE 时必填 */
    @Size(max = 64, message = "退回目标节点编号长度不能超过 64")
    private String backTargetNodeCode;

    /** 退回策略：PREV_NODE / SPECIFIED_NODE / TERMINATE */
    @Pattern(regexp = "PREV_NODE|SPECIFIED_NODE|TERMINATE", message = "退回策略取值非法")
    private String backStrategy;

    /** 审批意见是否必填：1-必填 / 0-非必填 */
    @Min(value = 0, message = "审批意见属性只能为 0 或 1")
    @Max(value = 1, message = "审批意见属性只能为 0 或 1")
    private Integer opinionRequired;

    /** 超时策略：REMIND / REMIND_BACK / ESCALATE / BACK_SUBMITTER / TERMINATE */
    @Pattern(regexp = "REMIND|REMIND_BACK|ESCALATE|BACK_SUBMITTER|TERMINATE", message = "超时策略取值非法")
    private String timeoutStrategy;

    /** 单节点时限（工作日），为空按紧急程度默认值计算 */
    @Min(value = 1, message = "单节点时限至少 1 个工作日")
    private Integer timeoutWorkdays;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
