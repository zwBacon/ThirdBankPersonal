package com.target.ufs.product.controller.stat;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.stat.ProfitStatSaveRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.dto.response.stat.ProfitDashboardVO;
import com.target.ufs.product.entity.stat.AurumProfitStat;
import com.target.ufs.product.service.stat.ProfitStatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/profit-stats")
@RequiredArgsConstructor
public class ProfitStatController {

    private final ProfitStatService profitStatService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProfitStat>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String statDate,
            @RequestParam(required = false) Long productId) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(profitStatService.page(pageNum, pageSize, statDate, productId));
    }

    @GetMapping("/dashboard")
    public Result<ProfitDashboardVO> dashboard(@RequestParam(required = false) String timeRange) {
        timeRange = (timeRange == null || timeRange.isBlank()) ? bizProps.getProfitDefaultTimerange() : timeRange;
        return Result.ok(profitStatService.dashboard(timeRange));
    }

    @PostMapping
    public Result<IdVO> save(@Valid @RequestBody ProfitStatSaveRequest request) {
        return Result.ok(IdVO.of(profitStatService.save(request, userContext.getOperatorId())));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        profitStatService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
