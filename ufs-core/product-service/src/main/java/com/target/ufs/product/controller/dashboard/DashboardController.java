package com.target.ufs.product.controller.dashboard;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.response.dashboard.DashboardOverviewVO;
import com.target.ufs.product.service.dashboard.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final ProductBizProperties bizProps;

    @GetMapping("/overview")
    public Result<DashboardOverviewVO> overview(
            @RequestParam(required = false) Integer trendMonths,
            @RequestParam(required = false) Integer expireTopN,
            @RequestParam(required = false) Integer activityTopN,
            @RequestParam(required = false) Integer salesTopN) {
        trendMonths = (trendMonths == null || trendMonths <= 0) ? bizProps.getDashboardTrendMonths() : trendMonths;
        expireTopN = (expireTopN == null || expireTopN <= 0) ? bizProps.getDashboardExpireTopN() : expireTopN;
        activityTopN = (activityTopN == null || activityTopN <= 0) ? bizProps.getDashboardActivityTopN() : activityTopN;
        salesTopN = (salesTopN == null || salesTopN <= 0) ? bizProps.getDashboardSalesTopN() : salesTopN;
        return Result.ok(dashboardService.overview(trendMonths, expireTopN, activityTopN, salesTopN));
    }
}
