package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 超时统计明细：按审批人维度聚合审批超时退回任务数。
 */
@Data
public class TimeoutStatItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 审批人 userId */
    private Long approverId;

    /** 审批人姓名 */
    private String approverName;

    /** 超时任务数 */
    private Long total;
}
