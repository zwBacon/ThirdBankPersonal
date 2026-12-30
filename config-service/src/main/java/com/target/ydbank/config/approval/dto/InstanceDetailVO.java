package com.target.ydbank.config.approval.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 审批实例详情：含任务清单与审批历史。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InstanceDetailVO extends InstanceVO {

    private static final long serialVersionUID = 1L;

    /** 任务清单，按节点顺序升序 */
    private List<TaskVO> tasks;

    /** 审批历史，按动作时间升序 */
    private List<HistoryVO> histories;
}
