package com.target.ufs.product.controller.stat;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.stat.SalesStatSaveRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.dto.response.stat.SalesDashboardVO;
import com.target.ufs.product.entity.stat.AurumSalesDailyStat;
import com.target.ufs.product.service.stat.SalesStatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/sales-stats")
@RequiredArgsConstructor
public class SalesStatController {

    private final SalesStatService salesStatService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumSalesDailyStat>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String statDate,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String channelCode) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(salesStatService.page(pageNum, pageSize, statDate, productId, channelCode));
    }

    @GetMapping("/summary")
    public Result<Map<String, String>> summary(
            @RequestParam(required = false) String statDate,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String channelCode) {
        return Result.ok(salesStatService.summary(statDate, productId, channelCode));
    }

    @GetMapping("/dashboard")
    public Result<SalesDashboardVO> dashboard(@RequestParam(required = false) String timeRange) {
        timeRange = (timeRange == null || timeRange.isBlank()) ? bizProps.getSalesDefaultTimerange() : timeRange;
        return Result.ok(salesStatService.dashboard(timeRange));
    }

    @PostMapping
    public Result<IdVO> save(@Valid @RequestBody SalesStatSaveRequest request) {
        return Result.ok(IdVO.of(salesStatService.save(request, userContext.getOperatorId())));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        salesStatService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
