package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审批实例视图。
 */
@Data
public class InstanceVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 审批实例编号 */
    private String instanceNo;

    /** 审批流模板 ID */
    private Long flowId;

    /** 审批流模板名称 */
    private String flowName;

    /** 业务类型 */
    private String bizType;

    /** 业务对象 ID */
    private String bizId;

    /** 业务对象编号 */
    private String bizNo;

    /** 任务标题 */
    private String title;

    /** 紧急程度 */
    private String urgency;

    /** 提交人 userId */
    private Long submitUserId;

    /** 提交人姓名 */
    private String submitUserName;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 当前节点 ID */
    private Long currentNodeId;

    /** 当前节点名称 */
    private String currentNodeName;

    /** 实例状态 */
    private String status;

    /** 累计超时次数 */
    private Integer timeoutCount;

    /** 最晚结束时间 */
    private LocalDateTime deadline;

    /** 实际结束时间 */
    private LocalDateTime finishTime;

    /** 乐观锁版本号 */
    private Integer version;
}
