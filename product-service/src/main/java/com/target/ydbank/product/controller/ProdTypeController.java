package com.target.ydbank.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.ProdTypeAddDTO;
import com.target.ydbank.product.dto.ProdTypeQueryDTO;
import com.target.ydbank.product.dto.ProdTypeUpdateDTO;
import com.target.ydbank.product.dto.ProdTypeVO;
import com.target.ydbank.product.service.ProdTypeService;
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

/**
 * 产品类型管理接口。
 * <p>
 * 依据《产品中心》11.2：新增、修改、启用与停用、查询；
 * 产品类型决定字段集合、附件清单与校验规则，字段定义版本由 {@code fieldVersion} 标识。
 * <p>
 * [待确认] 说明书菜单树未定义「产品类型管理」页面，权限资源按未归类注册（page 为空），
 * 待菜单建立后在权限管理中归类。
 */
@RestController
@RequestMapping("/product/type")
@Validated
public class ProdTypeController {

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final ProdTypeService prodTypeService;

    public ProdTypeController(ProdTypeService prodTypeService) {
        this.prodTypeService = prodTypeService;
    }

    /**
     * 新增产品类型。
     */
    @Permission(code = "PRODUCT_TYPE_CREATE", name = "产品类型新增", type = PermissionType.CREATE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody ProdTypeAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(prodTypeService.add(dto, idempotentKey));
    }

    /**
     * 修改产品类型，编码与产品大类不可修改。
     */
    @Permission(code = "PRODUCT_TYPE_UPDATE", name = "产品类型修改", type = PermissionType.UPDATE)
    @PutMapping("/{prodTypeId}")
    public Result<Void> update(@PathVariable("prodTypeId") Long prodTypeId,
                               @Valid @RequestBody ProdTypeUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        prodTypeService.update(prodTypeId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用产品类型，理财类暂不启用。
     */
    @Permission(code = "PRODUCT_TYPE_ENABLE", name = "产品类型启用", type = PermissionType.UPDATE)
    @PostMapping("/{prodTypeId}/enable")
    public Result<Void> enable(@PathVariable("prodTypeId") Long prodTypeId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        prodTypeService.enable(prodTypeId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用产品类型。
     */
    @Permission(code = "PRODUCT_TYPE_DISABLE", name = "产品类型停用", type = PermissionType.UPDATE)
    @PostMapping("/{prodTypeId}/disable")
    public Result<Void> disable(@PathVariable("prodTypeId") Long prodTypeId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        prodTypeService.disable(prodTypeId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询产品类型详情。
     */
    @Permission(code = "PRODUCT_TYPE_QUERY", name = "产品类型详情查询", type = PermissionType.QUERY)
    @GetMapping("/{prodTypeId}")
    public Result<ProdTypeVO> get(@PathVariable("prodTypeId") Long prodTypeId) {
        return Result.ok(prodTypeService.get(prodTypeId));
    }

    /**
     * 分页查询产品类型。
     */
    @Permission(code = "PRODUCT_TYPE_LIST", name = "产品类型列表查询", type = PermissionType.QUERY)
    @GetMapping
    public Result<Page<ProdTypeVO>> page(@Valid ProdTypeQueryDTO query) {
        return Result.ok(prodTypeService.page(query));
    }
}
