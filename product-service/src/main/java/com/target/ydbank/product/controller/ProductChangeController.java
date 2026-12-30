package com.target.ydbank.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.ChangeCompareVO;
import com.target.ydbank.product.dto.ChangeImpactVO;
import com.target.ydbank.product.dto.ChangeInitiateDTO;
import com.target.ydbank.product.dto.ChangeItemDTO;
import com.target.ydbank.product.dto.ChangeSubmitDTO;
import com.target.ydbank.product.dto.ChangeVersionDetailVO;
import com.target.ydbank.product.dto.ChangeVersionQueryDTO;
import com.target.ydbank.product.dto.ChangeVersionVO;
import com.target.ydbank.product.service.ProductChangeService;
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
 * 产品变更接口。
 * <p>
 * 依据《产品中心》11.10：发起变更、填写变更项、比对变更前后值、提交变更审批、
 * 设置生效日期与查询变更历史；写操作统一携带幂等键（R-035）。
 */
@RestController
@RequestMapping("/product/change")
@Validated
public class ProductChangeController {

    /** 所属页面菜单编码：产品变更 */
    private static final String CHANGE_PAGE = "PRODUCT_MAINTAIN_CHANGE";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final ProductChangeService productChangeService;

    public ProductChangeController(ProductChangeService productChangeService) {
        this.productChangeService = productChangeService;
    }

    /**
     * 发起产品变更：生成新版本草稿并快照变更前要素。
     */
    @Permission(code = "PRODUCT_CHANGE_CREATE", name = "产品变更发起",
            type = PermissionType.CREATE, page = CHANGE_PAGE)
    @PostMapping("/{productId}")
    public Result<Long> initiate(@PathVariable("productId") Long productId,
                                 @Valid @RequestBody ChangeInitiateDTO dto,
                                 @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                 String idempotentKey) {
        return Result.ok(productChangeService.initiate(productId, dto, idempotentKey));
    }

    /**
     * 填写变更项。
     */
    @Permission(code = "PRODUCT_CHANGE_UPDATE", name = "产品变更填写",
            type = PermissionType.UPDATE, page = CHANGE_PAGE)
    @PutMapping("/{versionId}/items")
    public Result<Void> saveItems(@PathVariable("versionId") Long versionId,
                                  @Valid @RequestBody List<ChangeItemDTO> items,
                                  @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                  String idempotentKey) {
        productChangeService.saveItems(versionId, items, idempotentKey);
        return Result.ok();
    }

    /**
     * 变更前后值比对。
     */
    @Permission(code = "PRODUCT_CHANGE_COMPARE", name = "产品变更比对",
            type = PermissionType.QUERY, page = CHANGE_PAGE)
    @GetMapping("/{versionId}/compare")
    public Result<ChangeCompareVO> compare(@PathVariable("versionId") Long versionId) {
        return Result.ok(productChangeService.compare(versionId));
    }

    /**
     * 存量业务影响评估：关键要素变更提交前须确认。
     */
    @Permission(code = "PRODUCT_CHANGE_IMPACT", name = "产品变更影响评估",
            type = PermissionType.QUERY, page = CHANGE_PAGE)
    @GetMapping("/{versionId}/impact")
    public Result<ChangeImpactVO> impact(@PathVariable("versionId") Long versionId) {
        return Result.ok(productChangeService.impact(versionId));
    }

    /**
     * 提交变更审批；超级管理员强制变更版本直接生效。
     */
    @Permission(code = "PRODUCT_CHANGE_SUBMIT", name = "产品变更提交审批",
            type = PermissionType.TRADE, page = CHANGE_PAGE)
    @PostMapping("/{versionId}/submit")
    public Result<Void> submit(@PathVariable("versionId") Long versionId,
                               @RequestBody(required = false) ChangeSubmitDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                               String idempotentKey) {
        productChangeService.submit(versionId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 变更历史分页查询。
     */
    @Permission(code = "PRODUCT_CHANGE_LIST", name = "产品变更历史查询",
            type = PermissionType.QUERY, page = CHANGE_PAGE)
    @GetMapping
    public Result<Page<ChangeVersionVO>> page(@Valid ChangeVersionQueryDTO query) {
        return Result.ok(productChangeService.page(query));
    }

    /**
     * 变更版本详情：含变更项比对与关键要素清单。
     */
    @Permission(code = "PRODUCT_CHANGE_DETAIL", name = "产品变更详情查询",
            type = PermissionType.QUERY, page = CHANGE_PAGE)
    @GetMapping("/{versionId}")
    public Result<ChangeVersionDetailVO> detail(@PathVariable("versionId") Long versionId) {
        return Result.ok(productChangeService.detail(versionId));
    }
}
