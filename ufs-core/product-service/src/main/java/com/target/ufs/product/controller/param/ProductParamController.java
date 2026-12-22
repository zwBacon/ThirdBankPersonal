package com.target.ufs.product.controller.param;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.dto.request.param.ProductParamSaveRequest;
import com.target.ufs.product.dto.response.param.ProductParamVO;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.service.param.ProductParamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/product-params")
@RequiredArgsConstructor
public class ProductParamController {

    private final ProductParamService productParamService;
    private final UserContext userContext;

    @GetMapping("/{productId}")
    public Result<ProductParamVO> get(@PathVariable Long productId) {
        return Result.ok(productParamService.getByProduct(productId));
    }

    @PostMapping
    public Result<Boolean> save(@Valid @RequestBody ProductParamSaveRequest request) {
        productParamService.saveParams(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/{productId}/versions")
    public Result<List<AurumProductParamVersion>> versions(@PathVariable Long productId) {
        return Result.ok(productParamService.listVersions(productId));
    }

    @GetMapping("/versions/{versionId}")
    public Result<ProductParamVO> version(@PathVariable Long versionId) {
        return Result.ok(productParamService.getVersionParams(versionId));
    }

    /** §4.5：不传 body 时发布该产品最新版本 */
    @PostMapping("/{productId}/publish")
    public Result<Map<String, String>> publish(@PathVariable Long productId,
                                               @RequestBody(required = false) Map<String, String> body) {
        Long versionId = (body == null || body.get("versionId") == null)
                ? null : Long.valueOf(body.get("versionId"));
        Long publishedId = productParamService.publish(productId, versionId, userContext.getOperatorId());
        return Result.ok(Map.of("versionId", String.valueOf(publishedId)));
    }

    @PostMapping("/{productId}/rollback")
    public Result<Map<String, String>> rollback(@PathVariable Long productId,
                                                @RequestBody Map<String, String> body) {
        String versionId = body.containsKey("targetVersionId") ? body.get("targetVersionId") : body.get("versionId");
        Long newVersionId = productParamService.rollback(productId, Long.valueOf(versionId),
                userContext.getOperatorId());
        return Result.ok(Map.of("newVersionId", String.valueOf(newVersionId)));
    }
}
