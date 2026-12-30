package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审批历史视图：Timeline 展示节点流转。
 */
@Data
public class HistoryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 所属审批实例 ID */
    private Long instanceId;

    /** 关联审批任务 ID */
    private Long taskId;

    /** 节点 ID */
    private Long nodeId;

    /** 节点名称 */
    private String nodeName;

    /** 动作 */
    private String action;

    /** 操作人 userId */
    private Long operatorId;

    /** 操作人姓名 */
    private String operatorName;

    /** 审批意见 */
    private String opinion;

    /** 动作发生时间 */
    private LocalDateTime actionTime;

    /** 节点停留时长（分钟） */
    private Integer stayMinutes;
}
