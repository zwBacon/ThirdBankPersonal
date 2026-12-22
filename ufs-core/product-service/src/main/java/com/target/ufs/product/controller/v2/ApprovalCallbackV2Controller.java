package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.request.ApprovalCallbackRequest;
import com.target.ufs.product.service.v2.ApprovalCallbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * T18：审批回调（契约 §2.15，仅内网；网关封禁 {@code /v2/internal/**}）。
 */
@RestController
@RequestMapping("/v2/internal/approvals")
@RequiredArgsConstructor
public class ApprovalCallbackV2Controller {

    private final ApprovalCallbackService callbackService;

    @PostMapping("/callback")
    public Result<Map<String, Object>> callback(@RequestBody ApprovalCallbackRequest body) {
        return Result.ok(callbackService.callback(body));
    }
}
