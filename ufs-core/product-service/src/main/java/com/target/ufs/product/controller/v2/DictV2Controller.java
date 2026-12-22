package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.request.DictBatchRequest;
import com.target.ufs.product.dto.v2.response.DictBatchResp;
import com.target.ufs.product.service.v2.DictBatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * T05：字典批量查询（契约 §2.7）。
 */
@RestController
@RequestMapping("/v2/dicts")
@RequiredArgsConstructor
public class DictV2Controller {

    private final DictBatchService dictBatchService;

    @PostMapping("/batch")
    public Result<DictBatchResp> batch(@RequestBody(required = false) DictBatchRequest request) {
        return Result.ok(dictBatchService.batch(request == null ? null : request.getTypeCodes()));
    }
}
