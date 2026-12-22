package com.target.ufs.product.controller.shelf;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.shelf.ShelfBatchExecuteRequest;
import com.target.ufs.product.dto.request.shelf.ShelfCreateRequest;
import com.target.ufs.product.dto.request.shelf.ShelfExecuteRequest;
import com.target.ufs.product.dto.response.common.CountsVO;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.shelf.AurumProductShelf;
import com.target.ufs.product.service.shelf.ProductShelfService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/product-shelves")
@RequiredArgsConstructor
public class ProductShelfController {

    private final ProductShelfService productShelfService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductShelf>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) String executeStatus) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(productShelfService.page(pageNum, pageSize, productId, actionType, executeStatus));
    }

    @GetMapping("/status-count")
    public Result<CountsVO> statusCount(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String actionType) {
        return Result.ok(CountsVO.of(productShelfService.statusCount(productId, actionType)));
    }

    @PostMapping
    public Result<IdVO> create(@Valid @RequestBody ShelfCreateRequest request) {
        return Result.ok(IdVO.of(productShelfService.create(request, userContext.getOperatorId())));
    }

    @PostMapping("/{id}/execute")
    public Result<Boolean> execute(@PathVariable Long id,
                                   @RequestBody(required = false) ShelfExecuteRequest request) {
        String ip = request == null ? null : request.getIpAddress();
        productShelfService.execute(id, userContext.getOperatorId(), ip);
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/batch-execute")
    public Result<Map<String, Object>> batchExecute(@Valid @RequestBody ShelfBatchExecuteRequest request) {
        String ip = request.getIpAddress() == null ? bizProps.getDefaultIpAddress() : request.getIpAddress();
        return Result.ok(productShelfService.batchExecute(request.getIds(), userContext.getOperatorId(), ip));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        productShelfService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
