package com.target.ufs.product.controller.evaluation;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.evaluation.EvaluationSaveReq;
import com.target.ufs.product.entity.evaluation.AurumProductEvaluation;
import com.target.ufs.product.service.evaluation.EvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 产品后评价（BACKEND_V2 §4.7）。 */
@RestController
@RequestMapping("/product-evaluations")
@RequiredArgsConstructor
public class EvaluationController {

    private final EvaluationService evaluationService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumProductEvaluation>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String evaluationConclusion,
            @RequestParam(required = false) String evaluatePeriod) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(evaluationService.page(pageNum, pageSize, productId,
                evaluationConclusion, evaluatePeriod));
    }

    @GetMapping("/product/{productId}")
    public Result<List<AurumProductEvaluation>> listByProduct(@PathVariable Long productId) {
        return Result.ok(evaluationService.listByProduct(productId));
    }

    @PostMapping
    public Result<Map<String, String>> create(@RequestBody EvaluationSaveReq req) {
        Long id = evaluationService.create(req, userContext.getOperatorId());
        return Result.ok(Map.of("id", String.valueOf(id)));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @RequestBody EvaluationSaveReq req) {
        evaluationService.update(id, req, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/trigger-action")
    public Result<Map<String, String>> triggerAction(@PathVariable Long id) {
        String action = evaluationService.triggerAction(id, userContext.getOperatorId());
        return Result.ok(Map.of("triggerAction", action));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        evaluationService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
