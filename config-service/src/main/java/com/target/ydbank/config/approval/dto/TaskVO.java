package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审批任务视图。
 */
@Data
public class TaskVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 所属审批实例 ID */
    private Long instanceId;

    /** 所属实例编号 */
    private String instanceNo;

    /** 任务标题 */
    private String title;

    /** 业务类型 */
    private String bizType;

    /** 业务对象编号 */
    private String bizNo;

    /** 节点 ID */
    private Long nodeId;

    /** 节点名称 */
    private String nodeName;

    /** 节点顺序 */
    private Integer nodeSeq;

    /** 审批人 userId */
    private Long approverId;

    /** 审批人姓名 */
    private String approverName;

    /** 紧急程度 */
    private String urgency;

    /** 任务状态 */
    private String status;

    /** 任务开始时间 */
    private LocalDateTime startTime;

    /** 任务结束时间 */
    private LocalDateTime endTime;

    /** 任务最晚结束时间 */
    private LocalDateTime deadline;

    /** 停留时长（分钟） */
    private Integer stayMinutes;

    /** 审批意见 */
    private String opinion;

    /** 乐观锁版本号 */
    private Integer version;
}
