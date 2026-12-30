package com.target.ydbank.config.approval.enums;

import java.util.Locale;

/**
 * 节点超时策略，对应 plt_approval_node.timeout_strategy。
 * <p>
 * DDL 默认值为 REMIND_BACK（提醒为主），REMIND 与 REMIND_BACK 均按「提醒并保持任务待审批」执行；
 * 其余取值按各自策略流转，具体阈值口径见 docs/progress.md「待确认」。
 */
public enum TimeoutStrategy {

    /** 提醒：写提醒留痕，任务保持待审批 */
    REMIND,

    /** 提醒（默认）：写提醒留痕，任务保持待审批 */
    REMIND_BACK,

    /** 上升上级：提醒并转办至上一节点审批人，无上一节点时仅提醒 */
    ESCALATE,

    /** 退回提交人：任务与实例置审批超时退回 */
    BACK_SUBMITTER,

    /** 终止流程 */
    TERMINATE;

    /**
     * 按编码解析，空值或非法值回落默认提醒策略。
     */
    public static TimeoutStrategy fromCode(String code) {
        if (code == null || code.isBlank()) {
            return REMIND_BACK;
        }
        try {
            return valueOf(code.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return REMIND_BACK;
        }
    }
}
