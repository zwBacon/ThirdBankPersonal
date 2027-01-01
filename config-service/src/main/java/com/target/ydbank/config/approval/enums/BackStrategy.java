package com.target.ydbank.config.approval.enums;

/**
 * 节点退回策略，对应 plt_approval_node.back_strategy。
 */
public enum BackStrategy {

    /** 退回上一节点；首节点没有上一节点，不允许配置与执行 */
    PREV_NODE,

    /** 退回指定节点；按节点 back_target_node_code 定位当前节点之前的目标节点 */
    SPECIFIED_NODE,

    /** 终止流程 */
    TERMINATE
}
