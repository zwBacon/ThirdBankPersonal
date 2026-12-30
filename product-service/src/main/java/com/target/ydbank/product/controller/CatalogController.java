package com.target.ydbank.product.controller;

import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.CatalogAddDTO;
import com.target.ydbank.product.dto.CatalogUpdateDTO;
import com.target.ydbank.product.dto.CatalogVO;
import com.target.ydbank.product.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 产品目录接口。
 * <p>
 * 依据《产品中心》11.1、11.2：归属「产品创建 · 产品目录」页面；
 * 目录编码全局唯一且创建后不可修改，写操作携带幂等键。
 */
@RestController
@RequestMapping("/product/catalog")
@Validated
public class CatalogController {

    /** 所属页面菜单编码：产品目录 */
    private static final String PAGE_CODE = "PRODUCT_CREATE_CATALOG";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /**
     * 新增产品目录。
     */
    @Permission(code = "PRODUCT_CATALOG_CREATE", name = "产品目录新增",
            type = PermissionType.CREATE, page = PAGE_CODE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody CatalogAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(catalogService.add(dto, idempotentKey));
    }

    /**
     * 修改产品目录，目录编码与上级目录不可修改。
     */
    @Permission(code = "PRODUCT_CATALOG_UPDATE", name = "产品目录修改",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PutMapping("/{catalogId}")
    public Result<Void> update(@PathVariable("catalogId") Long catalogId,
                               @Valid @RequestBody CatalogUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        catalogService.update(catalogId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用产品目录。
     */
    @Permission(code = "PRODUCT_CATALOG_STATUS", name = "产品目录启停",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{catalogId}/enable")
    public Result<Void> enable(@PathVariable("catalogId") Long catalogId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        catalogService.enable(catalogId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用产品目录。
     */
    @Permission(code = "PRODUCT_CATALOG_STATUS", name = "产品目录启停",
            type = PermissionType.UPDATE, page = PAGE_CODE)
    @PostMapping("/{catalogId}/disable")
    public Result<Void> disable(@PathVariable("catalogId") Long catalogId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        catalogService.disable(catalogId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询产品目录详情。
     */
    @Permission(code = "PRODUCT_CATALOG_QUERY", name = "产品目录查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/{catalogId}")
    public Result<CatalogVO> get(@PathVariable("catalogId") Long catalogId) {
        return Result.ok(catalogService.get(catalogId));
    }

    /**
     * 查询产品目录树。
     */
    @Permission(code = "PRODUCT_CATALOG_QUERY", name = "产品目录查询",
            type = PermissionType.QUERY, page = PAGE_CODE)
    @GetMapping("/tree")
    public Result<List<CatalogVO>> tree() {
        return Result.ok(catalogService.tree());
    }
}
