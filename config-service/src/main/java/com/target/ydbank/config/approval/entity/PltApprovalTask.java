package com.target.ydbank.config.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 审批任务，对应 plt_approval_task：待审批人处理的最小单元，状态流转使用条件更新（R-034）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_approval_task")
public class PltApprovalTask extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 所属审批实例 ID */
    private Long instanceId;

    /** 所属节点 ID */
    private Long nodeId;

    /** 节点名称快照 */
    private String nodeName;

    /** 节点顺序快照 */
    private Integer nodeSeq;

    /** 审批人 userId */
    private Long approverId;

    /** 审批人姓名快照 */
    private String approverName;

    /** 紧急程度 */
    private String urgency;

    /** 任务状态 */
    private String status;

    /** 任务开始时间 */
    private LocalDateTime startTime;

    /** 任务实际结束时间 */
    private LocalDateTime endTime;

    /** 任务最晚结束时间，按模块工作日计算 */
    private LocalDateTime deadline;

    /** 任务停留时长（分钟），结束时写入 */
    private Integer stayMinutes;

    /** 审批意见 */
    private String opinion;

    /** 转办来源 userId */
    private Long transferFromId;

    /** 转办目标 userId */
    private Long transferToId;

    /** 备注 */
    private String remark;
}
