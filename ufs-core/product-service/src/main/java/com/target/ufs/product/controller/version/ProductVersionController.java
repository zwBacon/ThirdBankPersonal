package com.target.ufs.product.controller.version;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.response.version.VersionCompareVO;
import com.target.ufs.product.entity.version.AurumProductVersion;
import com.target.ufs.product.service.version.ProductVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/product-versions")
@RequiredArgsConstructor
public class ProductVersionController {

    private final ProductVersionService productVersionService;

    @GetMapping("/product/{productId}")
    public Result<List<AurumProductVersion>> listByProduct(@PathVariable Long productId) {
        return Result.ok(productVersionService.listByProduct(productId));
    }

    @GetMapping("/{id}/compare")
    public Result<VersionCompareVO> compare(@PathVariable Long id,
                                            @RequestParam(required = false) Long baseVersionId) {
        return Result.ok(productVersionService.compare(id, baseVersionId));
    }
}
