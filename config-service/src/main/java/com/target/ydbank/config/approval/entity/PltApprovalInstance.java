package com.target.ydbank.config.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 审批实例，对应 plt_approval_instance：创建时快照节点配置，模板变更不影响在途实例。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_approval_instance")
public class PltApprovalInstance extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 审批实例编号，业务唯一 */
    private String instanceNo;

    /** 审批流模板 ID */
    private Long flowId;

    /** 审批流模板名称快照 */
    private String flowName;

    /** 业务类型 */
    private String bizType;

    /** 业务对象 ID */
    private String bizId;

    /** 业务对象编号 */
    private String bizNo;

    /** 任务标题，按模板前缀加业务标题生成 */
    private String title;

    /** 紧急程度：NORMAL / IMPORTANT / URGENT */
    private String urgency;

    /** 提交人 userId */
    private Long submitUserId;

    /** 提交人姓名快照 */
    private String submitUserName;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 当前节点 ID */
    private Long currentNodeId;

    /** 当前节点名称快照 */
    private String currentNodeName;

    /** 实例状态 */
    private String status;

    /** 节点配置快照 JSON，提交时固化 */
    private String nodeSnapshot;

    /** 累计超时次数 */
    private Integer timeoutCount;

    /** 最晚结束时间，按模块工作日计算 */
    private LocalDateTime deadline;

    /** 实际结束时间 */
    private LocalDateTime finishTime;

    /** 备注 */
    private String remark;
}
