package com.target.ufs.product.controller.disclosure;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.disclosure.DisclosureSaveReq;
import com.target.ufs.product.entity.disclosure.AurumDisclosure;
import com.target.ufs.product.service.disclosure.DisclosureService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 信息披露（BACKEND_V2 §4.6）。 */
@RestController
@RequestMapping("/disclosures")
@RequiredArgsConstructor
public class DisclosureController {

    private final DisclosureService disclosureService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumDisclosure>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String disclosureType,
            @RequestParam(required = false) String completionStatus,
            @RequestParam(required = false) String planDateStart,
            @RequestParam(required = false) String planDateEnd) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(disclosureService.page(pageNum, pageSize, productId, disclosureType,
                completionStatus, planDateStart, planDateEnd));
    }

    @GetMapping("/product/{productId}")
    public Result<List<AurumDisclosure>> listByProduct(@PathVariable Long productId) {
        return Result.ok(disclosureService.listByProduct(productId));
    }

    @GetMapping("/{id}")
    public Result<AurumDisclosure> detail(@PathVariable Long id) {
        return Result.ok(disclosureService.detail(id));
    }

    @PostMapping
    public Result<Map<String, String>> create(@RequestBody DisclosureSaveReq req) {
        Long id = disclosureService.create(req, userContext.getOperatorId());
        return Result.ok(Map.of("id", String.valueOf(id)));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @RequestBody DisclosureSaveReq req) {
        disclosureService.update(id, req, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/complete")
    public Result<Boolean> complete(@PathVariable Long id,
                                    @RequestBody(required = false) DisclosureSaveReq req) {
        disclosureService.complete(id, req, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        disclosureService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
