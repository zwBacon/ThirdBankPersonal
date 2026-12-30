package com.target.ydbank.config.approval.enums;

import java.util.Locale;

/**
 * 紧急程度与时限，对应《平台能力》10.2 紧急程度与时限表。
 * <p>
 * 流程总时限与单节点时限一律按任务所属模块工作日计算（R-018）；
 * 表中「单节点时限」作为默认时限，节点显式配置 timeout_workdays 时以其为准。
 */
public enum ApprovalUrgency {

    /** 普通：流程 7 个工作日，单节点 2 个工作日 */
    NORMAL(7, 2),

    /** 重要：流程 5 个工作日，单节点 1 个工作日 */
    IMPORTANT(5, 1),

    /** 紧急：流程 3 个工作日，单节点 1 个工作日 */
    URGENT(3, 1);

    private final int flowWorkdays;

    private final int nodeWorkdays;

    ApprovalUrgency(int flowWorkdays, int nodeWorkdays) {
        this.flowWorkdays = flowWorkdays;
        this.nodeWorkdays = nodeWorkdays;
    }

    public int getFlowWorkdays() {
        return flowWorkdays;
    }

    public int getNodeWorkdays() {
        return nodeWorkdays;
    }

    /**
     * 按编码解析，空值或非法值回落普通级。
     */
    public static ApprovalUrgency fromCode(String code) {
        if (code == null || code.isBlank()) {
            return NORMAL;
        }
        try {
            return valueOf(code.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return NORMAL;
        }
    }
}
