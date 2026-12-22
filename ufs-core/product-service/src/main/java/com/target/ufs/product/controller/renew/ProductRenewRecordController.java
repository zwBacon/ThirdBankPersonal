package com.target.ufs.product.controller.renew;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.renew.RenewExecuteRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.renew.AurumProductRenewRecord;
import com.target.ufs.product.service.renew.ProductRenewRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/product-renew-records")
@RequiredArgsConstructor
public class ProductRenewRecordController {

    private final ProductRenewRecordService productRenewRecordService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductRenewRecord>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String renewStatus,
            @RequestParam(required = false) String renewType,
            @RequestParam(required = false) String renewDate) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(productRenewRecordService.page(
                pageNum, pageSize, productId, renewStatus, renewType, renewDate));
    }

    @PostMapping("/execute")
    public Result<IdVO> execute(@Valid @RequestBody RenewExecuteRequest request) {
        return Result.ok(IdVO.of(productRenewRecordService.execute(request, userContext.getOperatorId())));
    }

    @PostMapping("/{id}/cancel")
    public Result<Boolean> cancel(@PathVariable Long id) {
        productRenewRecordService.cancel(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }
}
