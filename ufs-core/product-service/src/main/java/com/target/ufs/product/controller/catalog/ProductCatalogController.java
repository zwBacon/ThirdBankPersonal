package com.target.ufs.product.controller.catalog;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.catalog.CatalogSaveReq;
import com.target.ufs.product.dto.response.catalog.CatalogNodeVO;
import com.target.ufs.product.service.catalog.ProductCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 产品目录（BACKEND_V2 §4.2）。 */
@RestController
@RequestMapping("/product-catalogs")
@RequiredArgsConstructor
public class ProductCatalogController {

    private final ProductCatalogService catalogService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/tree")
    public Result<List<CatalogNodeVO>> tree(
            @RequestParam(required = false) String productType) {
        return Result.ok(catalogService.tree(productType));
    }

    @GetMapping("/page")
    public Result<Page<CatalogNodeVO>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String parentId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String businessLine,
            @RequestParam(required = false) String productType) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(catalogService.page(pageNum, pageSize, parentId, keyword, businessLine, productType));
    }

    @GetMapping("/{id}")
    public Result<CatalogNodeVO> detail(@PathVariable Long id) {
        return Result.ok(catalogService.detail(id));
    }

    @PostMapping
    public Result<java.util.Map<String, String>> create(@RequestBody CatalogSaveReq req) {
        Long id = catalogService.create(req, userContext.getOperatorId());
        return Result.ok(java.util.Map.of("id", String.valueOf(id)));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @RequestBody CatalogSaveReq req) {
        catalogService.update(id, req, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        catalogService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
