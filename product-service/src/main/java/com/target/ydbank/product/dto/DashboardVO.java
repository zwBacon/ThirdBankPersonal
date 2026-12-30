package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 产品看板指标：产品总数、状态与类型分布、本期新增、待审批、即将到期与最近操作动态。
 */
@Data
public class DashboardVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品总数 */
    private Long totalCount;

    /** 各状态分布 */
    private List<NameCountVO> statusDistribution;

    /** 各类型分布 */
    private List<NameCountVO> typeDistribution;

    /** 本期新增（本自然月） */
    private Long newCount;

    /** 待审批数量 */
    private Long pendingApprovalCount;

    /** 即将到期数量（30 天内到期） */
    private Long expiringCount;

    /** 最近操作动态 */
    private List<OperationLogVO> recentOperations;

    /** 统计时间 */
    private LocalDateTime statTime;
}
