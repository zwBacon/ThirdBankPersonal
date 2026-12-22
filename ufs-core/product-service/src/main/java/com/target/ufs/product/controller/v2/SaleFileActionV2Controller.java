package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.request.SaleFileCommandRequest;
import com.target.ufs.product.dto.v2.response.SaleFileListResp;
import com.target.ufs.product.service.v2.SaleFileCommandService;
import com.target.ufs.product.service.v2.action.ActionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * T16：1+9 生成 / 上传 / 豁免 / 复核（契约 §2.7）。
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class SaleFileActionV2Controller {

    private final SaleFileCommandService commandService;

    @PostMapping("/{id}/sale-files/generate")
    public Result<SaleFileListResp> generate(@PathVariable String id,
                                             @RequestBody(required = false) SaleFileCommandRequest body) {
        return Result.ok(commandService.generate(id, body == null ? new SaleFileCommandRequest() : body));
    }

    @PostMapping("/{id}/sale-files/upload")
    public Result<SaleFileListResp> upload(@PathVariable String id,
                                           @RequestBody SaleFileCommandRequest body) {
        return Result.ok(commandService.upload(id, body == null ? new SaleFileCommandRequest() : body));
    }

    @PostMapping("/{id}/sale-files/{docType}/waive")
    public Result<ActionResponse> waive(@PathVariable String id,
                                        @PathVariable String docType,
                                        @RequestBody(required = false) SaleFileCommandRequest body) {
        SaleFileCommandRequest req = body == null ? new SaleFileCommandRequest() : body;
        if (req.getItemCode() == null || req.getItemCode().isBlank()) {
            req.setItemCode(docType);
        }
        return Result.ok(commandService.waive(id, req));
    }

    @PostMapping("/{id}/sale-files/verify")
    public Result<ActionResponse> verify(@PathVariable String id,
                                         @RequestBody SaleFileCommandRequest body) {
        return Result.ok(commandService.verify(id, body == null ? new SaleFileCommandRequest() : body));
    }
}
