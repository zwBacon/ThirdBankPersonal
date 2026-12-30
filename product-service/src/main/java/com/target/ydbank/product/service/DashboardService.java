package com.target.ydbank.product.service;

import com.target.ydbank.product.dto.DashboardVO;

/**
 * 产品看板服务。
 * <p>
 * 依据《产品中心》11.11：产品总数、各状态分布、各类型分布、本期新增、
 * 待审批数量、即将到期数量与最近操作动态。
 */
public interface DashboardService {

    /**
     * 产品看板指标汇总，非超级管理员仅统计本人产品。
     */
    DashboardVO overview();
}
