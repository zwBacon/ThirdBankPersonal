package com.target.ydbank.config.approval.enums;

/**
 * 节点退回策略，对应 plt_approval_node.back_strategy。
 */
public enum BackStrategy {

    /** 退回上一节点；首节点退回时回到提交人（实例置待提交） */
    PREV_NODE,

    /** 退回指定节点；当前表结构未定义目标节点字段，暂按上一节点处理 [待确认] */
    SPECIFIED_NODE,

    /** 终止流程 */
    TERMINATE
}
