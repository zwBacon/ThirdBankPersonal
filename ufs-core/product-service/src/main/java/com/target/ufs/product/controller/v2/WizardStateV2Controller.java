package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.response.WizardStateResp;
import com.target.ufs.product.service.v2.WizardStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * T10：向导状态（契约 §2.11）。
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class WizardStateV2Controller {

    private final WizardStateService wizardStateService;

    @GetMapping("/{id}/wizard-state")
    public Result<WizardStateResp> state(@PathVariable String id) {
        return Result.ok(wizardStateService.get(id));
    }
}
