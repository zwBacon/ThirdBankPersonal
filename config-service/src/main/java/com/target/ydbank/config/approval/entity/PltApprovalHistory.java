package com.target.ydbank.config.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 审批历史，对应 plt_approval_history：只读留痕，超时、退回、终止、转办均须记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_approval_history")
public class PltApprovalHistory extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 所属审批实例 ID */
    private Long instanceId;

    /** 关联审批任务 ID */
    private Long taskId;

    /** 节点 ID */
    private Long nodeId;

    /** 节点名称快照 */
    private String nodeName;

    /** 动作：SUBMIT / APPROVE / REJECT / RETURN / TIMEOUT_RETURN / TRANSFER / TERMINATE / REMIND */
    private String action;

    /** 操作人 userId */
    private Long operatorId;

    /** 操作人姓名快照 */
    private String operatorName;

    /** 审批意见 */
    private String opinion;

    /** 动作发生时间 */
    private LocalDateTime actionTime;

    /** 该节点停留时长（分钟） */
    private Integer stayMinutes;
}
