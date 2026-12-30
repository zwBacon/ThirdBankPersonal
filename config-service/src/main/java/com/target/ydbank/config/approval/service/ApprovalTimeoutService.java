package com.target.ydbank.config.approval.service;

import com.target.ydbank.config.approval.dto.TimeoutStatVO;

/**
 * 审批超时服务：每日 08:00 扫描超时任务并按节点超时策略执行，提供超时统计。
 * <p>
 * 依据《平台能力》10.2：时限按任务所属模块工作日计算（R-018）；
 * 超时统计口径扣除请假日与非工作日。
 */
public interface ApprovalTimeoutService {

    /**
     * 扫描超时任务并执行节点超时策略。
     *
     * @return 本次命中的超时任务数
     */
    int scan();

    /**
     * 超时统计：总量与按审批人明细。
     */
    TimeoutStatVO statistics(String moduleCode);
}
