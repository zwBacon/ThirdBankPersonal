package com.target.ydbank.config.approval.support;

import com.target.ydbank.config.approval.service.ApprovalTimeoutService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 审批超时扫描任务：每日 08:00 执行，按节点超时策略处理到期任务。
 * <p>
 * 依据《平台能力》10.2「每日 08:00 扫描超时任务」；本服务以 Spring 定时任务承载，
 * 批量调度模块接入 XXL-Job 后可直接调用 {@link #scan()} 复用同一实现。
 */
@Component
public class ApprovalTimeoutJob {

    private final ApprovalTimeoutService approvalTimeoutService;

    public ApprovalTimeoutJob(ApprovalTimeoutService approvalTimeoutService) {
        this.approvalTimeoutService = approvalTimeoutService;
    }

    /**
     * 每日 08:00 扫描超时任务。
     */
    @Scheduled(cron = "0 0 8 * * ?")
    public void scheduledScan() {
        scan();
    }

    /**
     * 超时扫描入口，供调度平台手动触发。
     *
     * @return 本次命中的超时任务数
     */
    public int scan() {
        return approvalTimeoutService.scan();
    }
}
