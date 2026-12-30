package com.target.ydbank.product.controller;

import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.DashboardVO;
import com.target.ydbank.product.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 产品看板接口：产品总数、状态与类型分布、本期新增、待审批、即将到期与最近操作动态。
 * <p>
 * 依据《产品中心》11.11。
 */
@RestController
@RequestMapping("/product/dashboard")
public class DashboardController {

    /** 所属页面菜单编码：产品看板 */
    private static final String BOARD_PAGE = "PRODUCT_DASHBOARD_BOARD";

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * 产品看板指标汇总。
     */
    @Permission(code = "PRODUCT_DASHBOARD_VIEW", name = "产品看板查询",
            type = PermissionType.QUERY, page = BOARD_PAGE)
    @GetMapping("/board")
    public Result<DashboardVO> board() {
        return Result.ok(dashboardService.overview());
    }
}
