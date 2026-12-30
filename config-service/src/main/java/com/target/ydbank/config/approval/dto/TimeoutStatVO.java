package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 超时统计视图：总量与按审批人明细。
 */
@Data
public class TimeoutStatVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 超时退回任务总量 */
    private Long total;

    /** 按审批人明细 */
    private List<TimeoutStatItemVO> items;
}
