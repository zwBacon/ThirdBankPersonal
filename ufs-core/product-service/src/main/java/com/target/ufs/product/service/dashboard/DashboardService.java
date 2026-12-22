package com.target.ufs.product.service.dashboard;


import com.target.ufs.product.dto.response.dashboard.DashboardOverviewVO;

public interface DashboardService {
    DashboardOverviewVO overview(int trendMonths, int expireTopN, int activityTopN, int salesTopN);
}