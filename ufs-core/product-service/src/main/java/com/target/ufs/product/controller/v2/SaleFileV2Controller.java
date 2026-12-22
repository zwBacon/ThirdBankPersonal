package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.response.SaleFileListResp;
import com.target.ufs.product.service.v2.SaleFileQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * T07：1+9 逐项读取（契约 §2.7）；生成/上传/豁免/复核动作见第 3 轮。
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class SaleFileV2Controller {

    private final SaleFileQueryService saleFileQueryService;

    @GetMapping("/{id}/sale-files")
    public Result<SaleFileListResp> list(@PathVariable String id,
                                         @RequestParam(required = false) String paramVersionId) {
        return Result.ok(saleFileQueryService.get(id, paramVersionId));
    }
}
