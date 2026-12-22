package com.target.ufs.product.controller.shelf;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.response.common.CountsVO;
import com.target.ufs.product.entity.shelf.AurumProductShelfLog;
import com.target.ufs.product.service.shelf.ProductShelfLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/product-shelf-logs")
@RequiredArgsConstructor
public class ProductShelfLogController {

    private final ProductShelfLogService productShelfLogService;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductShelfLog>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) String operatorId,
            @RequestParam(required = false) String executedAtStart,
            @RequestParam(required = false) String executedAtEnd) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(productShelfLogService.page(
                pageNum, pageSize, productId, actionType, operatorId, executedAtStart, executedAtEnd));
    }

    @GetMapping("/action-count")
    public Result<CountsVO> actionCount(@RequestParam(required = false) Long productId) {
        return Result.ok(CountsVO.of(productShelfLogService.actionCount(productId)));
    }
}
