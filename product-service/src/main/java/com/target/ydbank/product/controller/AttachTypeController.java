package com.target.ydbank.product.controller;

import com.target.ydbank.iam.core.Permission;
import com.target.ydbank.iam.core.PermissionType;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.product.dto.AttachTypeAddDTO;
import com.target.ydbank.product.dto.AttachTypeQueryDTO;
import com.target.ydbank.product.dto.AttachTypeUpdateDTO;
import com.target.ydbank.product.dto.AttachTypeVO;
import com.target.ydbank.product.service.AttachTypeService;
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
 * 产品附件类型管理接口。
 * <p>
 * 依据《产品中心》11.2：按产品类型配置附件编码、名称、是否必需、是否可生成、排序。
 * <p>
 * [待确认] 说明书菜单树未定义「附件类型管理」页面，权限资源按未归类注册（page 为空）。
 */
@RestController
@RequestMapping("/product/attach-type")
@Validated
public class AttachTypeController {

    /** 写操作幂等键请求头 */
    private static final String IDEMPOTENT_KEY_HEADER = "Idempotent-Key";

    private final AttachTypeService attachTypeService;

    public AttachTypeController(AttachTypeService attachTypeService) {
        this.attachTypeService = attachTypeService;
    }

    /**
     * 新增附件类型。
     */
    @Permission(code = "PRODUCT_ATTACH_TYPE_CREATE", name = "附件类型新增", type = PermissionType.CREATE)
    @PostMapping
    public Result<Long> add(@Valid @RequestBody AttachTypeAddDTO dto,
                            @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        return Result.ok(attachTypeService.add(dto, idempotentKey));
    }

    /**
     * 修改附件类型，附件编码不可修改。
     */
    @Permission(code = "PRODUCT_ATTACH_TYPE_UPDATE", name = "附件类型修改", type = PermissionType.UPDATE)
    @PutMapping("/{attachTypeId}")
    public Result<Void> update(@PathVariable("attachTypeId") Long attachTypeId,
                               @Valid @RequestBody AttachTypeUpdateDTO dto,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        attachTypeService.update(attachTypeId, dto, idempotentKey);
        return Result.ok();
    }

    /**
     * 启用附件类型。
     */
    @Permission(code = "PRODUCT_ATTACH_TYPE_ENABLE", name = "附件类型启用", type = PermissionType.UPDATE)
    @PostMapping("/{attachTypeId}/enable")
    public Result<Void> enable(@PathVariable("attachTypeId") Long attachTypeId,
                               @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        attachTypeService.enable(attachTypeId, idempotentKey);
        return Result.ok();
    }

    /**
     * 停用附件类型。
     */
    @Permission(code = "PRODUCT_ATTACH_TYPE_DISABLE", name = "附件类型停用", type = PermissionType.UPDATE)
    @PostMapping("/{attachTypeId}/disable")
    public Result<Void> disable(@PathVariable("attachTypeId") Long attachTypeId,
                                @RequestHeader(value = IDEMPOTENT_KEY_HEADER, required = false) String idempotentKey) {
        attachTypeService.disable(attachTypeId, idempotentKey);
        return Result.ok();
    }

    /**
     * 查询附件类型清单。
     */
    @Permission(code = "PRODUCT_ATTACH_TYPE_LIST", name = "附件类型列表查询", type = PermissionType.QUERY)
    @GetMapping("/list")
    public Result<List<AttachTypeVO>> list(@Valid AttachTypeQueryDTO query) {
        return Result.ok(attachTypeService.list(query));
    }

    /**
     * 查询附件类型详情。
     */
    @Permission(code = "PRODUCT_ATTACH_TYPE_QUERY", name = "附件类型详情查询", type = PermissionType.QUERY)
    @GetMapping("/{attachTypeId}")
    public Result<AttachTypeVO> get(@PathVariable("attachTypeId") Long attachTypeId) {
        return Result.ok(attachTypeService.get(attachTypeId));
    }
}
