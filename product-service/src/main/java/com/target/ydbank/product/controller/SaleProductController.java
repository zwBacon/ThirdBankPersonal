package com.target.ydbank.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.SaleProductQueryDTO;
import com.target.ydbank.product.dto.SaleProductVO;
import com.target.ydbank.product.service.SaleProductService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 可售产品视图接口：只读展示已上架可售产品，按渠道与机构过滤。
 * <p>
 * 依据《产品中心》11.9：视图只读，不提供任何写能力。
 */
@RestController
@RequestMapping("/product/sale")
@Validated
public class SaleProductController {

    /** 所属页面菜单编码：可售产品视图 */
    private static final String SALE_VIEW_PAGE = "PRODUCT_DASHBOARD_SALE_VIEW";

    private final SaleProductService saleProductService;

    public SaleProductController(SaleProductService saleProductService) {
        this.saleProductService = saleProductService;
    }

    /**
     * 可售产品分页查询。
     */
    @Permission(code = "PRODUCT_SALE_LIST", name = "可售产品列表查询",
            type = PermissionType.QUERY, page = SALE_VIEW_PAGE)
    @GetMapping
    public Result<Page<SaleProductVO>> page(@Valid SaleProductQueryDTO query) {
        return Result.ok(saleProductService.page(query));
    }

    /**
     * 可售产品详情。
     */
    @Permission(code = "PRODUCT_SALE_DETAIL", name = "可售产品详情查询",
            type = PermissionType.QUERY, page = SALE_VIEW_PAGE)
    @GetMapping("/{productId}")
    public Result<SaleProductVO> detail(@PathVariable("productId") Long productId) {
        return Result.ok(saleProductService.detail(productId));
    }
}
