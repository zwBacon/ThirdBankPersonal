package com.target.ufs.product.controller.holding;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.response.holding.HoldingDashboardVO;
import com.target.ufs.product.entity.holding.AurumCustomerHolding;
import com.target.ufs.product.service.holding.CustomerHoldingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/customer-holdings")
@RequiredArgsConstructor
public class CustomerHoldingController {

    private final CustomerHoldingService customerHoldingService;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumCustomerHolding>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String holdingStatus,
            @RequestParam(required = false) String expireDateStart,
            @RequestParam(required = false) String expireDateEnd) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(customerHoldingService.page(
                pageNum, pageSize, customerId, productId, holdingStatus, expireDateStart, expireDateEnd));
    }

    @GetMapping("/dashboard")
    public Result<HoldingDashboardVO> dashboard(@RequestParam(required = false) Long productId) {
        return Result.ok(customerHoldingService.dashboard(productId));
    }
}
