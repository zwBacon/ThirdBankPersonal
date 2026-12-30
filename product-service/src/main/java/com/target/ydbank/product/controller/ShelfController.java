package com.target.ydbank.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.ChannelConfigDTO;
import com.target.ydbank.product.dto.ChannelPublishDTO;
import com.target.ydbank.product.dto.ProductChannelVO;
import com.target.ydbank.product.dto.SaleOrgSaveDTO;
import com.target.ydbank.product.dto.SaleOrgVO;
import com.target.ydbank.product.dto.ShelfPlanCreateDTO;
import com.target.ydbank.product.dto.ShelfPlanVO;
import com.target.ydbank.product.dto.ShelfRecordQueryDTO;
import com.target.ydbank.product.dto.ShelfRecordVO;
import com.target.ydbank.product.dto.ShelfStatusVO;
import com.target.ydbank.product.service.ShelfService;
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
 * 上下架管理接口。
 * <p>
 * 依据《产品中心》11.8：上架、下架、定时上下架、渠道发布、状态查询与操作记录；
 * 写操作统一携带幂等键（R-035），状态流转使用条件更新（R-034），全程审计。
 */
@RestController
@RequestMapping("/product/shelf")
@Validated
public class ShelfController {

    /** 所属页面菜单编码：上下架管理 */
    private static final String MANAGE_PAGE = "PRODUCT_SHELF_MANAGE";

    /** 所属页面菜单编码：渠道发布 */
    private static final String CHANNEL_PAGE = "PRODUCT_SHELF_CHANNEL";

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final ShelfService shelfService;

    public ShelfController(ShelfService shelfService) {
        this.shelfService = shelfService;
    }

    /**
     * 上架：仅发行审批通过且渠道、机构、发行日期校验通过的产品可上架。
     */
    @Permission(code = "PRODUCT_SHELF_ON", name = "产品上架",
            type = PermissionType.TRADE, page = MANAGE_PAGE)
    @PostMapping("/{productId}/shelf")
    public Result<Void> shelf(@PathVariable("productId") Long productId,
                              @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                              String idempotentKey) {
        shelfService.shelf(productId, idempotentKey);
        return Result.ok();
    }

    /**
     * 下架：下架后不可再售，存量持有不受影响。
     */
    @Permission(code = "PRODUCT_SHELF_OFF", name = "产品下架",
            type = PermissionType.TRADE, page = MANAGE_PAGE)
    @PostMapping("/{productId}/unshelf")
    public Result<Void> unshelf(@PathVariable("productId") Long productId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                String idempotentKey) {
        shelfService.unshelf(productId, idempotentKey);
        return Result.ok();
    }

    /**
     * 上下架状态查询：产品状态、渠道发布、可售机构与待执行计划。
     */
    @Permission(code = "PRODUCT_SHELF_STATUS", name = "上下架状态查询",
            type = PermissionType.QUERY, page = MANAGE_PAGE)
    @GetMapping("/{productId}/status")
    public Result<ShelfStatusVO> status(@PathVariable("productId") Long productId) {
        return Result.ok(shelfService.status(productId));
    }

    /**
     * 上下架操作记录分页查询。
     */
    @Permission(code = "PRODUCT_SHELF_RECORD", name = "上下架操作记录查询",
            type = PermissionType.QUERY, page = MANAGE_PAGE)
    @GetMapping("/{productId}/records")
    public Result<Page<ShelfRecordVO>> records(@PathVariable("productId") Long productId,
                                               @Valid ShelfRecordQueryDTO query) {
        query.setProductId(productId);
        return Result.ok(shelfService.records(query));
    }

    /**
     * 定时上下架计划查询。
     */
    @Permission(code = "PRODUCT_SHELF_PLAN_LIST", name = "定时上下架计划查询",
            type = PermissionType.QUERY, page = MANAGE_PAGE)
    @GetMapping("/{productId}/plans")
    public Result<List<ShelfPlanVO>> plans(@PathVariable("productId") Long productId) {
        return Result.ok(shelfService.plans(productId));
    }

    /**
     * 创建定时上下架计划。
     */
    @Permission(code = "PRODUCT_SHELF_PLAN_CREATE", name = "定时上下架计划创建",
            type = PermissionType.CREATE, page = MANAGE_PAGE)
    @PostMapping("/{productId}/plans")
    public Result<Long> schedule(@PathVariable("productId") Long productId,
                                 @Valid @RequestBody ShelfPlanCreateDTO dto,
                                 @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                 String idempotentKey) {
        return Result.ok(shelfService.schedule(productId, dto, idempotentKey));
    }

    /**
     * 取消待执行的定时上下架计划。
     */
    @Permission(code = "PRODUCT_SHELF_PLAN_CANCEL", name = "定时上下架计划取消",
            type = PermissionType.UPDATE, page = MANAGE_PAGE)
    @PostMapping("/plans/{planId}/cancel")
    public Result<Void> cancelPlan(@PathVariable("planId") Long planId,
                                   @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                   String idempotentKey) {
        shelfService.cancelPlan(planId, idempotentKey);
        return Result.ok();
    }

    /**
     * 执行到期计划：由批量调度平台触发。
     */
    @Permission(code = "PRODUCT_SHELF_PLAN_EXECUTE", name = "定时上下架计划执行",
            type = PermissionType.OTHER, page = MANAGE_PAGE)
    @PostMapping("/plans/execute")
    public Result<Integer> executePlans() {
        return Result.ok(shelfService.executeDuePlans());
    }

    /**
     * 渠道与发布状态查询。
     */
    @Permission(code = "PRODUCT_CHANNEL_LIST", name = "销售渠道查询",
            type = PermissionType.QUERY, page = CHANNEL_PAGE)
    @GetMapping("/{productId}/channels")
    public Result<List<ProductChannelVO>> channels(@PathVariable("productId") Long productId) {
        return Result.ok(shelfService.channels(productId));
    }

    /**
     * 渠道配置：新增或更新渠道名称，不影响已有发布状态。
     */
    @Permission(code = "PRODUCT_CHANNEL_SAVE", name = "销售渠道配置",
            type = PermissionType.UPDATE, page = CHANNEL_PAGE)
    @PutMapping("/{productId}/channels")
    public Result<Void> saveChannels(@PathVariable("productId") Long productId,
                                     @Valid @RequestBody List<ChannelConfigDTO> channels,
                                     @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                     String idempotentKey) {
        shelfService.saveChannels(productId, channels, idempotentKey);
        return Result.ok();
    }

    /**
     * 渠道发布：把指定渠道置为已发布。
     */
    @Permission(code = "PRODUCT_CHANNEL_PUBLISH", name = "渠道发布",
            type = PermissionType.TRADE, page = CHANNEL_PAGE)
    @PostMapping("/{productId}/channels/publish")
    public Result<Void> publishChannels(@PathVariable("productId") Long productId,
                                        @Valid @RequestBody ChannelPublishDTO dto,
                                        @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                        String idempotentKey) {
        shelfService.publishChannels(productId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 渠道下线：把指定已发布渠道置为已下线。
     */
    @Permission(code = "PRODUCT_CHANNEL_OFFLINE", name = "渠道下线",
            type = PermissionType.TRADE, page = CHANNEL_PAGE)
    @PostMapping("/{productId}/channels/offline")
    public Result<Void> offlineChannels(@PathVariable("productId") Long productId,
                                        @Valid @RequestBody ChannelPublishDTO dto,
                                        @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                        String idempotentKey) {
        shelfService.offlineChannels(productId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 可售机构查询。
     */
    @Permission(code = "PRODUCT_SALE_ORG_LIST", name = "可售机构查询",
            type = PermissionType.QUERY, page = MANAGE_PAGE)
    @GetMapping("/{productId}/sale-orgs")
    public Result<List<SaleOrgVO>> saleOrgs(@PathVariable("productId") Long productId) {
        return Result.ok(shelfService.saleOrgs(productId));
    }

    /**
     * 可售机构保存：整体替换。
     */
    @Permission(code = "PRODUCT_SALE_ORG_SAVE", name = "可售机构配置",
            type = PermissionType.UPDATE, page = MANAGE_PAGE)
    @PutMapping("/{productId}/sale-orgs")
    public Result<Void> saveSaleOrgs(@PathVariable("productId") Long productId,
                                     @Valid @RequestBody List<SaleOrgSaveDTO> orgs,
                                     @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false)
                                     String idempotentKey) {
        shelfService.saveSaleOrgs(productId, orgs, idempotentKey);
        return Result.ok();
    }
}
