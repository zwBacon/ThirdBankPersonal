package com.target.ufs.product.controller.change;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.change.ChangeSaveRequest;
import com.target.ufs.product.dto.request.change.ChangeSubmitRequest;
import com.target.ufs.product.dto.response.change.ChangeDetailVO;
import com.target.ufs.product.dto.response.change.SubmitResultVO;
import com.target.ufs.product.dto.response.common.CountsVO;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.change.AurumProductChange;
import com.target.ufs.product.service.change.ProductChangeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/product-changes")
@RequiredArgsConstructor
public class ProductChangeController {

    private final ProductChangeService productChangeService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductChange>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String applyStatus,
            @RequestParam(required = false) String keyword) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(productChangeService.page(pageNum, pageSize, productId, status, applyStatus, keyword));
    }

    @GetMapping("/status-count")
    public Result<CountsVO> statusCount(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String keyword) {
        return Result.ok(CountsVO.of(productChangeService.statusCount(productId, keyword)));
    }

    @GetMapping("/{id}")
    public Result<ChangeDetailVO> detail(@PathVariable Long id) {
        return Result.ok(productChangeService.detail(id));
    }

    @PostMapping
    public Result<IdVO> create(@Valid @RequestBody ChangeSaveRequest request) {
        return Result.ok(IdVO.of(productChangeService.create(request, userContext.getOperatorId())));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody ChangeSaveRequest request) {
        productChangeService.update(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        productChangeService.delete(id);
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/submit")
    public Result<SubmitResultVO> submit(@PathVariable Long id,
                                         @Valid @RequestBody ChangeSubmitRequest request) {
        return Result.ok(productChangeService.submit(id, request.getFlowId(), userContext.getOperatorId()));
    }

    @PostMapping("/{id}/apply")
    public Result<IdVO> apply(@PathVariable Long id) {
        return Result.ok(IdVO.of(productChangeService.apply(id, userContext.getOperatorId())));
    }
}
