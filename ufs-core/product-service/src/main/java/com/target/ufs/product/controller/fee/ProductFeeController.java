package com.target.ufs.product.controller.fee;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.dto.request.fee.FeeSimulateRequest;
import com.target.ufs.product.dto.request.fee.ProductFeeSaveRequest;
import com.target.ufs.product.dto.response.fee.FeeSimulateResultVO;
import com.target.ufs.product.dto.response.fee.ProductFeeConfigVO;
import com.target.ufs.product.entity.audit.AurumAuditLog;
import com.target.ufs.product.service.fee.ProductFeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ProductFeeController {

    private final ProductFeeService productFeeService;
    private final UserContext userContext;

    @GetMapping("/product-fees/{productId}")
    public Result<ProductFeeConfigVO> detail(@PathVariable Long productId) {
        return Result.ok(productFeeService.getFeeConfig(productId));
    }

    @PostMapping("/product-fees")
    public Result<Boolean> save(@Valid @RequestBody ProductFeeSaveRequest request) {
        productFeeService.saveFeeConfig(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/product-fees/{productId}")
    public Result<Boolean> delete(@PathVariable Long productId) {
        productFeeService.deleteFeeConfig(productId);
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/product-fees/{productId}/simulate")
    public Result<FeeSimulateResultVO> simulate(@PathVariable Long productId,
                                                @RequestBody FeeSimulateRequest request) {
        return Result.ok(productFeeService.simulate(productId, request));
    }

    @GetMapping("/fee-change-logs/product/{productId}")
    public Result<List<AurumAuditLog>> feeChangeLogs(@PathVariable Long productId) {
        return Result.ok(productFeeService.getFeeChangeLogs(productId));
    }
}
